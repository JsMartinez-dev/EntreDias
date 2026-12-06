package co.entredias.application.media;

import co.entredias.domain.media.MediaRepository.Key;
import java.net.URI;

public interface ObjectStorage {
  boolean enabled();

  void put(Key key, String mime, byte[] bytes);

  URI location(Key key);

  void delete(Key key);
}
