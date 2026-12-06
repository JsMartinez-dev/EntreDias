package co.entredias.application.media;

import static co.entredias.application.media.MediaCases.*;
import static co.entredias.domain.Failure.Reason.*;

import co.entredias.application.Transactions;
import co.entredias.domain.Failure;
import co.entredias.domain.media.*;
import co.entredias.domain.media.MediaRepository.Key;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public record MediaService(MediaRepository media, ObjectStorage storage, Transactions tx, AudioCompressionPort audio)
    implements Operations {
  private static final System.Logger LOG = System.getLogger(MediaService.class.getName());

  public Stored upload(UUID owner, Path source, AudioCompressionPort.Format format) {
    try {
      long sourceSize = Files.size(source);
      String mime;
      try (var stream = Files.newInputStream(source)) {
        mime = MediaRules.inspect(stream.readNBytes(12), sourceSize);
      }
      int originalSize = Math.toIntExact(sourceSize);
      if (!mime.startsWith("audio/")) return store(owner, source, mime, originalSize);
      try (var output = new TemporaryMedia()) {
        var result = audio.optimize(source, output.path(), format);
        var saved = store(owner, result.path(), result.mime(), originalSize);
        double reduction = 100d * (originalSize - saved.size()) / originalSize;
        LOG.log(System.Logger.Level.INFO,
            "Audio stored: original_bytes={0}, stored_bytes={1}, reduction_percent={2}, mime={3}",
            originalSize, saved.size(), Math.round(reduction * 10) / 10.0, saved.type());
        return saved;
      }
    } catch (IOException ex) {
      throw new Failure(STORAGE_UNAVAILABLE);
    }
  }

  private Stored store(UUID owner, Path file, String mime, int originalSize) throws IOException {
    var key = new Key(owner, UUID.randomUUID());
    long fileSize = Files.size(file);
    if (fileSize > MediaRules.MAX_UPLOAD) throw new Failure(TOO_LARGE);
    int size = (int) fileSize;
    boolean remote = storage.enabled();
    tx.run(
        () -> {
          if (media.lockQuota(owner) + size > MediaRules.QUOTA) throw new Failure(TOO_LARGE);
          media.reserve(key, mime, size, originalSize, remote ? null : file);
        });
    if (remote)
      tx.run(
          () -> {
            if (!media.lockUpload(key)) throw new Failure(STORAGE_UNAVAILABLE);
            storage.put(key, mime, file);
            media.publish(key);
          });
    return new Stored(key.id(), mime, originalSize, size);
  }

  public Download read(UUID owner, UUID id) {
    var key = new Key(owner, id);
    var file = media.read(key).orElseThrow(() -> new Failure(NOT_FOUND));
    if (file.content() != null) return new Download(file.mime(), file.size(), file.content(), null);
    if (!storage.enabled()) throw new Failure(STORAGE_UNAVAILABLE);
    return new Download(file.mime(), file.size(), null, storage.location(key));
  }

  public void collect() {
    // Commit retirement before external deletion. Writers can only reference a ready row.
    tx.run(() -> media.lockCandidates(storage.enabled()).forEach(media::retireIfUnreferenced));
    tx.run(
        () -> {
          for (var key : media.lockRetired(storage.enabled())) {
            if (media.remote(key)) storage.delete(key);
            media.remove(key);
          }
        });
  }
}
