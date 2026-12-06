package co.entredias.presentation;

import static co.entredias.domain.journal.Journal.*;

import co.entredias.application.journal.JournalCases.Operations;
import co.entredias.domain.Failure;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/v1")
record JournalController(Operations journal, SessionIdentity sessions, ObjectMapper json) {
  record EditRequest(JsonNode version, String kind, Map<String, Object> content, Long resetVersion) {
    Edit toEdit(ObjectMapper json) {
      try {
        if (version == null
            || !version.isIntegralNumber()
            || !version.canConvertToLong()
            || content == null
            || json.writeValueAsString(content).length() > 1_000_000)
          throw new Failure(Failure.Reason.INVALID_INPUT);
      } catch (JacksonException e) {
        throw new Failure(Failure.Reason.INVALID_INPUT);
      }
      return new Edit(version.longValue(), kind, content, resetVersion == null ? 0 : resetVersion);
    }
  }

  @GetMapping("/years")
  List<Integer> years(HttpServletRequest session) {
    return journal.years(sessions.owner(session));
  }

  @PostMapping("/years/{year}")
  void createYear(@PathVariable int year, HttpServletRequest session) {
    journal.createYear(sessions.owner(session), year);
  }

  @GetMapping("/years/{year}")
  List<Month> months(@PathVariable int year, HttpServletRequest session) {
    return journal.months(sessions.owner(session), year);
  }

  @GetMapping("/boards/{year}/{month}")
  Board board(@PathVariable int year, @PathVariable int month,
      @RequestParam(defaultValue = "false") boolean overview, HttpServletRequest session) {
    return journal.board(new BoardKey(sessions.owner(session), year, month), overview);
  }

  @PutMapping("/boards/{year}/{month}")
  long editBoard(
      @PathVariable int year,
      @PathVariable int month,
      @RequestBody EditRequest request,
      HttpServletRequest session) {
    return journal.editBoard(
        new BoardKey(sessions.owner(session), year, month), request.toEdit(json));
  }

  @PutMapping("/boards/{year}/{month}/items/{id}")
  long saveItem(
      @PathVariable int year,
      @PathVariable int month,
      @PathVariable UUID id,
      @RequestBody EditRequest request,
      HttpServletRequest session) {
    return journal.saveItem(
        new BoardKey(sessions.owner(session), year, month), id, request.toEdit(json));
  }

  @DeleteMapping("/items/{id}")
  void deleteItem(@PathVariable UUID id, HttpServletRequest session) {
    journal.deleteItem(sessions.owner(session), id);
  }

  @DeleteMapping("/boards/{year}/{month}")
  void deleteBoard(@PathVariable int year, @PathVariable int month, HttpServletRequest session) {
    journal.deleteBoard(new BoardKey(sessions.owner(session), year, month));
  }

  @DeleteMapping("/boards/{year}/{month}/content")
  void clearBoard(@PathVariable int year, @PathVariable int month, @RequestParam long version,
      HttpServletRequest session) {
    journal.clearBoard(new BoardKey(sessions.owner(session), year, month), version);
  }

  @GetMapping("/trash")
  List<Trashed> trash(HttpServletRequest session) {
    return journal.trash(sessions.owner(session));
  }

  @PostMapping("/trash/items/{id}")
  void restoreItem(@PathVariable UUID id, HttpServletRequest session) {
    journal.restoreItem(sessions.owner(session), id);
  }

  @PostMapping("/trash/boards/{year}/{month}")
  void restoreBoard(@PathVariable int year, @PathVariable int month, HttpServletRequest session) {
    journal.restoreBoard(new BoardKey(sessions.owner(session), year, month));
  }
}
