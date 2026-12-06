package co.entredias.application.media;

import static co.entredias.application.media.MediaCases.*;
import static co.entredias.domain.Failure.Reason.*;

import co.entredias.application.Transactions;
import co.entredias.domain.Failure;
import co.entredias.domain.media.*;
import co.entredias.domain.media.MediaRepository.Key;
import java.util.UUID;

public record MediaService(MediaRepository media, ObjectStorage storage, Transactions tx)
    implements Operations {
  public Stored upload(UUID owner, byte[] data) {
    var key = new Key(owner, UUID.randomUUID());
    String mime = MediaRules.inspect(data);
    boolean remote = storage.enabled();
    tx.run(
        () -> {
          if (media.lockQuota(owner) + data.length > MediaRules.QUOTA) throw new Failure(TOO_LARGE);
          media.reserve(key, mime, data.length, remote ? null : data);
        });
    if (remote)
      tx.run(
          () -> {
            if (!media.lockUpload(key)) throw new Failure(STORAGE_UNAVAILABLE);
            storage.put(key, mime, data);
            media.publish(key);
          });
    return new Stored(key.id(), mime);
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
