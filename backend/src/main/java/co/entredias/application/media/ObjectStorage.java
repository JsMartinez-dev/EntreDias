package co.entredias.application.media;

import co.entredias.domain.media.MediaRepository.Key;
import java.net.URI;
import java.nio.file.Path;

public interface ObjectStorage {
  boolean enabled();

  void put(Key key, String mime, Path file);

  URI location(Key key);

  void delete(Key key);
}
