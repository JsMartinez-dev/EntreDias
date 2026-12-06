package co.entredias.domain.media;

import java.nio.file.Path;
import java.util.*;

public interface MediaRepository {
  record Key(UUID owner, UUID id) {
    public String objectKey() {
      return owner + "/" + id;
    }
  }

  record File(String mime, int size, java.util.function.Supplier<java.io.InputStream> content) {}

  long lockQuota(UUID owner);

  void reserve(Key key, String mime, int size, int originalSize, Path localFile);

  boolean lockUpload(Key key);

  void publish(Key key);

  Optional<File> read(Key key);

  List<Key> lockCandidates(boolean remoteEnabled);

  void retireIfUnreferenced(Key key);

  List<Key> lockRetired(boolean remoteEnabled);

  boolean remote(Key key);

  void remove(Key key);
}
