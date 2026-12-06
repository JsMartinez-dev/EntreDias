package co.entredias.infrastructure.media;

import static co.entredias.domain.Failure.Reason.*;

import co.entredias.application.media.AudioCompressionPort;
import co.entredias.application.media.TemporaryMedia;
import co.entredias.domain.Failure;
import co.entredias.domain.media.MediaRules;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
final class FfmpegAudioCompression implements AudioCompressionPort {
  private static final int SAMPLE_RATE = 48_000;
  private static final List<String> INPUT_LIMITS = List.of(
      "-protocol_whitelist", "file", "-format_whitelist", "mp3,wav,mov,aac,flac,ogg",
      "-max_streams", "16", "-probesize", "1048576", "-analyzeduration", "5000000");
  private final String ffmpeg;
  private final String ffprobe;
  private final int bitrate;
  private final int maxDuration;
  private final long timeout;
  private final Semaphore jobs;
  private final ObjectMapper json;

  FfmpegAudioCompression(
      @Value("${AUDIO_FFMPEG:ffmpeg}") String ffmpeg,
      @Value("${AUDIO_FFPROBE:ffprobe}") String ffprobe,
      @Value("${AUDIO_BITRATE_KBPS:96}") int bitrate,
      @Value("${AUDIO_TIMEOUT_SECONDS:60}") int timeout,
      @Value("${AUDIO_MAX_CONCURRENT:2}") int concurrency,
      @Value("${AUDIO_MAX_DURATION_SECONDS:1200}") int maxDuration,
      ObjectMapper json) {
    if (bitrate < 24 || bitrate > 256 || timeout < 1 || timeout > 600 ||
        concurrency < 1 || concurrency > 32 || maxDuration < 1 || maxDuration > 3600)
      throw new IllegalArgumentException("Invalid audio processing limits");
    this.ffmpeg = ffmpeg;
    this.ffprobe = ffprobe;
    this.bitrate = bitrate;
    this.timeout = Duration.ofSeconds(timeout).toNanos();
    this.jobs = new Semaphore(concurrency);
    this.maxDuration = maxDuration;
    this.json = json;
  }

  @Override
  public Result optimize(Path source, Path output, Format format) {
    if (!jobs.tryAcquire()) throw new Failure(AUDIO_PROCESSING_BUSY);
    long deadline = System.nanoTime() + timeout;
    try {
      long sourceSize = Files.size(source);
      var input = probe(source, deadline);
      if (!input.audioOnly()) throw new Failure(UNSUPPORTED_MEDIA);
      if (input.duration() > maxDuration) throw new Failure(TOO_LARGE);
      String originalMime = input.playableMime(format);
      boolean targetCodec = format == Format.OPUS ? input.opus() : input.mp4Aac();
      boolean alreadyOptimized = originalMime != null && targetCodec && input.sampleRate() == SAMPLE_RATE
          && sourceSize * 8.0 / input.duration() <= bitrate * 1100;
      if (alreadyOptimized) {
        run(command(source, List.of("-f", "null", "-")), deadline, null);
        return new Result(source, originalMime);
      }

      boolean opus = format == Format.OPUS;
      var encode = new ArrayList<>(List.of("-ar", Integer.toString(SAMPLE_RATE), "-ac",
          Integer.toString(Math.min(2, input.channels())), "-c:a", opus ? "libopus" : "aac",
          "-b:a", bitrate + "k"));
      if (opus) encode.addAll(List.of("-vbr", "on", "-application", "audio", "-f", "ogg"));
      else encode.addAll(List.of("-movflags", "+faststart", "-f", "mp4"));
      encode.addAll(List.of("-fs", Integer.toString(MediaRules.MAX_UPLOAD), output.toAbsolutePath().toString()));
      run(command(source, encode), deadline, null);
      long size = Files.size(output);
      if (originalMime != null && size >= sourceSize) return new Result(source, originalMime);
      if (size >= MediaRules.MAX_UPLOAD) throw new Failure(TOO_LARGE);
      var converted = probe(output, deadline);
      if (converted.duration() > maxDuration + 0.1) throw new Failure(TOO_LARGE);
      return new Result(output, opus ? "audio/ogg" : "audio/mp4");
    } catch (IOException ex) {
      throw new Failure(AUDIO_PROCESSING_UNAVAILABLE);
    } finally {
      jobs.release();
    }
  }

  private List<String> command(Path input, List<String> output) {
    var args = new ArrayList<>(List.of(ffmpeg, "-nostdin", "-hide_banner", "-loglevel",
        "error", "-y", "-xerror", "-max_alloc", "67108864", "-filter_threads", "1"));
    args.addAll(INPUT_LIMITS);
    args.addAll(List.of("-threads", "1", "-i", input.toAbsolutePath().toString(),
        "-map", "0:a:0", "-vn", "-sn", "-dn", "-map_metadata", "-1", "-map_chapters", "-1",
        "-threads", "1", "-t", Integer.toString(maxDuration + 1)));
    args.addAll(output);
    return args;
  }

  private AudioInfo probe(Path input, long deadline) throws IOException {
    var args = new ArrayList<>(List.of(ffprobe, "-v", "error", "-max_alloc", "67108864"));
    args.addAll(INPUT_LIMITS);
    args.addAll(List.of("-show_entries", "format=format_name,duration:"
        + "stream=codec_type,codec_name,channels,sample_rate:stream_disposition=attached_pic",
        "-of", "json", "-i", input.toAbsolutePath().toString()));
    try (var report = new TemporaryMedia()) {
      run(args, deadline, report.path());
      if (Files.size(report.path()) > 16_384) throw new Failure(INVALID_INPUT);
      var root = json.readTree(report.path().toFile());
      JsonNode audio = null;
      boolean audioOnly = true;
      for (var stream : root.path("streams")) {
        if ("audio".equals(stream.path("codec_type").asText()) && audio == null) audio = stream;
        else if (stream.path("disposition").path("attached_pic").asInt() != 1) audioOnly = false;
      }
      var container = root.path("format");
      double duration = container.path("duration").asDouble(0);
      if (audio == null || audio.path("channels").asInt() < 1 || duration <= 0 || !Double.isFinite(duration))
        throw new Failure(INVALID_INPUT);
      return new AudioInfo(container.path("format_name").asText().split(",")[0],
          audio.path("codec_name").asText(), audio.path("sample_rate").asInt(),
          audio.path("channels").asInt(), duration, audioOnly);
    }
  }

  private void run(List<String> args, long deadline, Path report) throws IOException {
    var builder = new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.DISCARD)
        .redirectOutput(report == null ? ProcessBuilder.Redirect.DISCARD : ProcessBuilder.Redirect.to(report.toFile()));
    builder.environment().keySet().removeIf(key ->
        !key.equalsIgnoreCase("PATH") && !key.equalsIgnoreCase("SystemRoot"));
    if (deadline - System.nanoTime() <= 0) throw new Failure(AUDIO_PROCESSING_TIMEOUT);
    var process = builder.start();
    try {
      process.getOutputStream().close();
      if (!process.waitFor(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS))
        throw new Failure(AUDIO_PROCESSING_TIMEOUT);
      if (process.exitValue() != 0) throw new Failure(
          report == null ? AUDIO_PROCESSING_FAILED : INVALID_INPUT);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new Failure(AUDIO_PROCESSING_UNAVAILABLE);
    } finally {
      if (process.isAlive()) {
        process.destroyForcibly();
        process.onExit().join();
      }
    }
  }

  private record AudioInfo(String container, String codec, int sampleRate, int channels,
                           double duration, boolean audioOnly) {
    boolean opus() { return container.equals("ogg") && codec.equals("opus"); }
    boolean mp4Aac() { return container.equals("mov") && codec.equals("aac"); }

    String playableMime(Format format) {
      if (!audioOnly || channels > 2) return null;
      if (mp4Aac()) return "audio/mp4";
      if (container.equals("mp3") && codec.equals("mp3")) return "audio/mpeg";
      if (container.equals("wav") && codec.equals("pcm_s16le")) return "audio/wav";
      if (container.equals("flac") && codec.equals("flac")) return "audio/flac";
      if (format == Format.OPUS && (opus() || (container.equals("ogg") && codec.equals("vorbis"))))
        return "audio/ogg";
      return null;
    }
  }
}
