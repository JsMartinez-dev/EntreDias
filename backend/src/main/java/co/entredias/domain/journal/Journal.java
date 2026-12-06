package co.entredias.domain.journal;

import static co.entredias.domain.Failure.Reason.INVALID_INPUT;

import co.entredias.domain.Failure;
import java.time.Instant;
import java.util.*;

public final class Journal {
  private Journal() {}

  public static void requireYear(int year) {
    if (year < 1 || year > 9999) throw new Failure(INVALID_INPUT);
  }

  public record BoardKey(UUID owner, int year, int month) {
    public BoardKey {
      Objects.requireNonNull(owner);
      requireYear(year);
      if (month < 1 || month > 12) throw new Failure(INVALID_INPUT);
    }
  }

  public record Month(int month, Map<String, Object> content, Instant deleted_at) {}

  public record Item(UUID id, String kind, long version, Map<String, Object> content) {}

  public record Board(long version, long resetVersion, Map<String, Object> content, List<Item> items) {}

  public record Trashed(
      UUID id, String kind, int year, int month, Map<String, Object> content, Instant deleted_at) {}

  public record Edit(long version, String kind, Map<String, Object> content, long resetVersion) {
    public Edit(long version, String kind, Map<String, Object> content) {
      this(version, kind, content, 0);
    }
  }
}
