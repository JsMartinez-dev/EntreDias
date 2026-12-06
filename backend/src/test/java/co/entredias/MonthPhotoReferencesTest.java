package co.entredias;

import static org.junit.jupiter.api.Assertions.*;

import co.entredias.domain.Failure;
import co.entredias.domain.journal.ContentRules;
import co.entredias.domain.journal.Journal.BoardKey;
import co.entredias.domain.journal.Journal.Edit;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MonthPhotoReferencesTest {
  private final BoardKey board = new BoardKey(UUID.randomUUID(), 2026, 2);

  @Test void bothPhotosRequireOwnedImages() {
    var print = UUID.randomUUID();
    var reflection = UUID.randomUUID();
    var edit = new Edit(1, null, Map.of("polaroidImage", "/api/v1/media/" + print,
        "reflectionImage", "/api/v1/media/" + reflection));
    assertEquals(Set.of(new ContentRules.Reference(print, "image/"),
        new ContentRules.Reference(reflection, "image/")), ContentRules.references(board, edit, false));
  }

  @Test void neitherPhotoAcceptsAnExternalUrl() {
    for (String field : Set.of("polaroidImage", "reflectionImage")) {
      var edit = new Edit(1, null, Map.of(field, "https://example.org/image.jpg"));
      assertThrows(Failure.class, () -> ContentRules.references(board, edit, false));
    }
  }
}
