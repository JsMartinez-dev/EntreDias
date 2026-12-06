package co.entredias.application.media;

import java.net.URI;
import java.util.UUID;

public final class MediaCases {
  private MediaCases() {}

  public record Stored(UUID id, String type) {}

  public record Download(String mime, int size, java.util.function.Supplier<java.io.InputStream> content, URI location) {}

  public interface UploadMediaUseCase {
    Stored upload(UUID owner, byte[] data);
  }

  public interface ReadMediaUseCase {
    Download read(UUID owner, UUID id);
  }

  public interface CollectMediaUseCase {
    void collect();
  }

  public interface Operations extends UploadMediaUseCase, ReadMediaUseCase, CollectMediaUseCase {}
}
