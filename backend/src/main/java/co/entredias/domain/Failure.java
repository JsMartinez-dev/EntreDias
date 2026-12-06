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
