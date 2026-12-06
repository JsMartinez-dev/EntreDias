package co.entredias.domain.journal;

import static co.entredias.domain.Failure.Reason.INVALID_INPUT;
import static co.entredias.domain.journal.Journal.*;

import co.entredias.domain.Failure;
import java.time.*;
import java.util.*;

public final class ContentRules {
  private ContentRules() {}

  private static final Set<String> KINDS =
      Set.of("entry", "memory", "photo", "track", "favorite", "learning", "goal", "page");

  public record Reference(UUID id, String mimePrefix) {}

  public static Set<Reference> references(BoardKey key, Edit edit, boolean item) {
    var c = edit.content();
    if (edit.version() < 0
        || c == null
        || (item && (edit.kind() == null || !KINDS.contains(edit.kind())))) throw invalid();
    for (String field : List.of("title", "text", "category", "quote", "date", "url", "image"))
      if (c.containsKey(field) && !(c.get(field) instanceof String)) throw invalid();
    String title = (String) c.getOrDefault("title", "");
    if (c.containsKey("reflectionText")
        && (!(c.get("reflectionText") instanceof String text) || text.length() > 500)) throw invalid();
    if (title.length() > 500 || (item && "page".equals(edit.kind()) && title.isBlank()))
      throw invalid();
    if (c.containsKey("done") && !(c.get("done") instanceof Boolean)) throw invalid();
    if (c.containsKey("date")) {
      try {
        var date = LocalDate.parse((String) c.get("date"));
        if (date.getYear() != key.year() || date.getMonthValue() != key.month()) throw invalid();
      } catch (DateTimeException ex) {
        throw invalid();
      }
    }
    var refs = new LinkedHashSet<Reference>();
    for (String field : List.of("image", "reflectionImage", "polaroidImage"))
      if (c.containsKey(field)) refs.add(reference(c.get(field), "image/"));
    if (c.containsKey("url")) refs.add(reference(c.get("url"), "audio/"));
    if (c.containsKey("blocks")) blocks(c.get("blocks"), 0, refs);
    return refs;
  }

  private static void blocks(Object value, int depth, Set<Reference> refs) {
    if (!(value instanceof List<?> nodes)) throw invalid();
    for (Object node : nodes) {
      if (depth > 20
          || !(node instanceof Map<?, ?> block)
          || !(block.get("type") instanceof String)) throw invalid();
      if (block.get("props") instanceof Map<?, ?> props
          && props.get("url") != null
          && !"".equals(props.get("url"))) refs.add(reference(props.get("url"), "image/"));
      if (block.containsKey("children")) blocks(block.get("children"), depth + 1, refs);
    }
  }

  private static Reference reference(Object value, String prefix) {
    String route = "/api/v1/media/";
    if (!(value instanceof String path) || !path.startsWith(route)) throw invalid();
    String raw = path.substring(route.length());
    try {
      UUID id = UUID.fromString(raw);
      if (!id.toString().equalsIgnoreCase(raw)) throw invalid();
      return new Reference(id, prefix);
    } catch (IllegalArgumentException ex) {
      throw invalid();
    }
  }

  private static Failure invalid() {
    return new Failure(INVALID_INPUT);
  }
}
