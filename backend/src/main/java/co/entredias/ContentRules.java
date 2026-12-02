package co.entredias;

import static co.entredias.Access.error;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class ContentRules {

  private final JdbcTemplate db;

  ContentRules(JdbcTemplate db) {
    this.db = db;
  }

  void check(UUID owner, int y, int m, String kind, JsonNode c) {
    if (c.has("date")) try {
      LocalDate date = LocalDate.parse(c.path("date").asText());
      if (date.getYear() != y || date.getMonthValue() != m) throw error(422);
    } catch (java.time.DateTimeException ex) {
      throw error(422);
    }
    if ("page".equals(kind) && c.path("title").asText().isBlank()) throw error(
      422
    );
    if (c.has("done") && !c.get("done").isBoolean()) throw error(422);
    if (c.has("image")) media(owner, c.get("image").asText(), "image/");
    if (c.has("url")) media(owner, c.get("url").asText(), "audio/");
    if (c.has("blocks")) {
      if (!c.get("blocks").isArray()) throw error(422);
      for (var b : c.get("blocks")) block(owner, b, 0);
    }
  }

  void block(UUID owner, JsonNode b, int depth) {
    if (depth > 20 || !b.isObject() || !b.path("type").isTextual()) throw error(
      422
    );
    var props = b.path("props");
    if (props.hasNonNull("url") && !props.path("url").asText().isBlank()) media(
      owner,
      props.path("url").asText(),
      "image/"
    );
    if (b.has("children")) {
      if (!b.get("children").isArray()) throw error(422);
      for (var child : b.get("children")) block(owner, child, depth + 1);
    }
  }

  void media(UUID owner, String path, String prefix) {
    if (!path.matches("/api/v1/media/[0-9a-fA-F-]{36}")) throw error(422);
    UUID id;
    try {
      id = UUID.fromString(path.substring(14));
    } catch (IllegalArgumentException e) {
      throw error(422);
    }
    if (
      db
        .queryForList(
          "select 1 from media where owner=? and id=? and mime like ? for share",
          owner,
          id,
          prefix + "%"
        )
        .isEmpty()
    ) throw error(422);
  }
}
