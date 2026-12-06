package co.entredias.domain;

public final class Failure extends RuntimeException {
  public enum Reason {
    INVALID_INPUT,
    UNAUTHENTICATED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    TOO_LARGE,
    UNSUPPORTED_MEDIA,
    RATE_LIMITED,
    AUDIO_PROCESSING_BUSY,
    AUDIO_PROCESSING_TIMEOUT,
    AUDIO_PROCESSING_FAILED,
    AUDIO_PROCESSING_UNAVAILABLE,
    STORAGE_UNAVAILABLE
  }

  private final Reason reason;

  public Failure(Reason reason) {
    super(reason.name());
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
