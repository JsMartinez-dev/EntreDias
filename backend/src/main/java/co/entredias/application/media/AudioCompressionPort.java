package co.entredias.application.media;

import java.nio.file.Path;

/** Selects the definitive file. The caller owns both paths and their cleanup. */
public interface AudioCompressionPort {
  enum Format { OPUS, AAC }

  record Result(Path path, String mime) {}

  Result optimize(Path source, Path output, Format format);
}
