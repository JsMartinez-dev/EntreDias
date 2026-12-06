package co.entredias.infrastructure.media;

import static co.entredias.application.media.AudioCompressionPort.Format.AAC;
import static co.entredias.application.media.AudioCompressionPort.Format.OPUS;
import static org.junit.jupiter.api.Assertions.*;

import co.entredias.domain.Failure;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "AUDIO_FFMPEG_TESTS", matches = "true")
class FfmpegAudioCompressionTest {
  @TempDir Path files;
  private final String ffmpeg = System.getenv().getOrDefault("AUDIO_FFMPEG", "ffmpeg");
  private final String ffprobe = System.getenv().getOrDefault("AUDIO_FFPROBE", "ffprobe");
  private final FfmpegAudioCompression audio =
      new FfmpegAudioCompression(ffmpeg, ffprobe, 96, 30, 1, 120, JsonMapper.builder().build());

  @Test void convertsEachSupportedContainerAndPreservesStereoAt48kHz() throws Exception {
    for (String extension : List.of("mp3", "wav", "m4a", "aac", "flac", "ogg")) {
      var input = tone(extension);
      var output = files.resolve(extension + ".processed");
      var result = audio.optimize(input, output, OPUS);
      assertEquals(output, result.path(), extension);
      assertEquals("audio/ogg", result.mime());
      String report = command(ffprobe, List.of("-v", "error", "-show_entries",
          "stream=codec_name,channels,sample_rate", "-of", "default=nw=1", result.path().toString()));
      assertTrue(report.contains("codec_name=opus") && report.contains("channels=2") &&
          report.contains("sample_rate=48000"), report);
    }
  }

  @Test void keepsAnOptimizedOpusFileAndPrefersSmallerCompatibleOriginal() throws Exception {
    var opus = files.resolve("optimized.ogg");
    command(ffmpeg, List.of("-y", "-loglevel", "error", "-f", "lavfi", "-i", "sine=frequency=440",
        "-t", "4", "-c:a", "libopus", "-b:a", "40k", opus.toString()));
    var unused = files.resolve("not-created");
    assertEquals(opus, audio.optimize(opus, unused, OPUS).path());
    assertFalse(Files.exists(unused));

    var mp3 = files.resolve("small.mp3");
    command(ffmpeg, List.of("-y", "-loglevel", "error", "-f", "lavfi", "-i", "anoisesrc=color=pink",
        "-t", "4", "-c:a", "libmp3lame", "-b:a", "24k", mp3.toString()));
    var candidate = files.resolve("candidate");
    var result = audio.optimize(mp3, candidate, OPUS);
    assertTrue(Files.size(candidate) > Files.size(mp3));
    assertEquals(mp3, result.path());
    assertEquals("audio/mpeg", result.mime());
  }

  @Test void producesAacFallbackAndRejectsDamagedFilesAndExcessDuration() throws Exception {
    var input = tone("wav");
    var result = audio.optimize(input, files.resolve("fallback"), AAC);
    assertEquals("audio/mp4", result.mime());
    assertTrue(command(ffprobe, List.of("-v", "error", "-show_entries", "stream=codec_name",
        "-of", "default=nw=1", result.path().toString())).contains("codec_name=aac"));
    var damaged = Files.writeString(files.resolve("broken"), "RIFFfakeWAVE");
    assertEquals(Failure.Reason.INVALID_INPUT,
        assertThrows(Failure.class, () -> audio.optimize(damaged, files.resolve("unused"), OPUS)).reason());
    var shortLimit = new FfmpegAudioCompression(ffmpeg, ffprobe, 96, 30, 1, 1, JsonMapper.builder().build());
    assertEquals(Failure.Reason.TOO_LARGE,
        assertThrows(Failure.class, () -> shortLimit.optimize(input, files.resolve("unused"), OPUS)).reason());
  }

  @Test void reducesAHighBitrateMp3FromTheRequestedSizeRange() throws Exception {
    var input = files.resolve("high.mp3");
    command(ffmpeg, List.of("-y", "-loglevel", "error", "-f", "lavfi", "-i",
        "anoisesrc=color=pink:amplitude=0.12:seed=42", "-ac", "2", "-t", "250",
        "-c:a", "libmp3lame", "-b:a", "192k", input.toString()));
    var compressor = new FfmpegAudioCompression(ffmpeg, ffprobe, 96, 45, 1, 300, JsonMapper.builder().build());
    var output = compressor.optimize(input, files.resolve("high.compressed"), OPUS);
    long before = Files.size(input), after = Files.size(output.path());
    double reduction = 100 * (1 - (double) after / before);
    System.out.printf("Synthetic MP3: %d → %d bytes (%.1f%% reduction)%n", before, after, reduction);
    assertTrue(before >= 5_000_000 && before <= 8_000_000);
    assertTrue(reduction >= 50);
  }

  private Path tone(String extension) throws Exception {
    var input = files.resolve("stereo." + extension);
    var signal = List.of("ogg", "flac").contains(extension)
        ? "aevalsrc=0.3*(random(0)-0.5)|0.3*(random(1)-0.5):s=44100"
        : "aevalsrc=0.3*sin(2*PI*440*t)|0.3*sin(2*PI*720*t):s=44100";
    var args = new ArrayList<>(List.of("-y", "-loglevel", "error", "-f", "lavfi", "-i", signal, "-t", "4"));
    if (extension.equals("mp3")) args.addAll(List.of("-b:a", "320k"));
    if (extension.equals("m4a") || extension.equals("aac")) args.addAll(List.of("-b:a", "256k"));
    if (extension.equals("ogg")) args.addAll(List.of("-c:a", "libvorbis", "-q:a", "10"));
    args.add(input.toString());
    command(ffmpeg, args);
    return input;
  }

  private String command(String executable, List<String> args) throws Exception {
    var command = new ArrayList<>(List.of(executable));
    command.addAll(args);
    var process = new ProcessBuilder(command).redirectErrorStream(true).start();
    String text = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    assertEquals(0, process.waitFor(), text);
    return text;
  }
}
