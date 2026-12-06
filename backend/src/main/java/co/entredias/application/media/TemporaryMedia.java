package co.entredias.application.media;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Owns one scratch file through processing and storage. */
public final class TemporaryMedia implements AutoCloseable {
  private static final System.Logger LOG = System.getLogger(TemporaryMedia.class.getName());
  private final Path path;

  public TemporaryMedia() throws IOException {
    path = Files.createTempFile("vala-media-", ".tmp");
  }

  public Path path() {
    return path;
  }

  @Override
  public void close() {
    try {
      Files.deleteIfExists(path);
    } catch (IOException ex) {
      LOG.log(System.Logger.Level.WARNING, "Could not remove a temporary media file");
    }
  }
}
