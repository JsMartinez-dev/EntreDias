package co.entredias;

import static co.entredias.Access.error;

import com.fasterxml.jackson.databind.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
class Journal {

  private final JdbcTemplate db;
  private final Access access;
  private final ObjectMapper json;
  private final ContentRules rules;

  Journal(
    JdbcTemplate db,
    Access access,
    ObjectMapper json,
    ContentRules rules
  ) {
    this.db = db;
    this.access = access;
    this.json = json;
    this.rules = rules;
  }

  record Edit(long version, JsonNode content, String kind) {}

  static final Set<String> KINDS = Set.of(
    "entry",
    "memory",
    "photo",
    "track",
    "favorite",
    "learning",
    "goal",
    "page"
  );

  void validate(Edit e) {
    if (
      e == null ||
      e.content() == null ||
      !e.content().isObject() ||
      e.content().toString().length() > 1_000_000 ||
      e.content().path("title").asText().length() > 500
    ) throw error(422);
  }

  @GetMapping("/years")
  List<Integer> years(HttpServletRequest r) {
    return db.queryForList(
      "select year from journal_year where owner=? order by year desc",
      Integer.class,
      access.owner(r)
    );
  }

  @PostMapping("/years/{year}")
  @Transactional
  void year(@PathVariable int year, HttpServletRequest r) {
    UUID owner = access.owner(r);
    if (year < 1 || year > 9999) throw error(422);
    if (
      db.update(
        "insert into journal_year values (?,?) on conflict do nothing",
        owner,
        year
      ) == 0
    ) throw error(409);
    db.update(
      "insert into board(owner,year,month) select ?,?,generate_series(1,12)",
      owner,
      year
    );
  }

  List<Map<String, Object>> read(String sql, Object... args) {
    var rows = db.queryForList(sql, args);
    for (var row : rows) {
      if (row.containsKey("content")) try {
        row.put("content", json.readTree((String) row.get("content")));
      } catch (Exception ex) {
        throw new IllegalStateException(ex);
      }
    }
    return rows;
  }

  void active(UUID id, int y, int m) {
    if (
      db
        .queryForList(
          "select 1 from board where owner=? and year=? and month=? and deleted_at is null for share",
          id,
          y,
          m
        )
        .isEmpty()
    ) throw error(404);
  }

  @GetMapping("/years/{y}")
  List<Map<String, Object>> boards(@PathVariable int y, HttpServletRequest r) {
    return read(
      "select month,content::text,deleted_at from board where owner=? and year=? order by month",
      access.owner(r),
      y
    );
  }

  @GetMapping("/boards/{y}/{m}")
  @Transactional
  Map<String, Object> board(
    @PathVariable int y,
    @PathVariable int m,
    HttpServletRequest r
  ) {
    var id = access.owner(r);
    active(id, y, m);
    var b = read(
      "select version,content::text from board where owner=? and year=? and month=?",
      id,
      y,
      m
    ).get(0);
    b.put(
      "items",
      read(
        "select id,kind,version,content::text from item where owner=? and year=? and month=? and deleted_at is null order by created_at desc,id",
        id,
        y,
        m
      )
    );
    return b;
  }

  @PutMapping("/boards/{y}/{m}")
  @Transactional
  long editBoard(
    @PathVariable int y,
    @PathVariable int m,
    @RequestBody Edit e,
    HttpServletRequest r
  ) {
    validate(e);
    rules.check(access.owner(r), y, m, null, e.content());
    validate(e);
    if (
      db.update(
        "update board set version=version+1,content=?::jsonb where owner=? and year=? and month=? and version=? and deleted_at is null",
        e.content().toString(),
        access.owner(r),
        y,
        m,
        e.version()
      ) == 0
    ) throw error(409);
    return e.version() + 1;
  }

  @PutMapping("/boards/{y}/{m}/items/{id}")
  @Transactional
  long put(
    @PathVariable int y,
    @PathVariable int m,
    @PathVariable UUID id,
    @RequestBody Edit e,
    HttpServletRequest r
  ) {
    var owner = access.owner(r);
    active(owner, y, m);
    validate(e);
    if (e.kind() == null || !KINDS.contains(e.kind())) throw error(422);
    rules.check(owner, y, m, e.kind(), e.content());
    var data = e.content().toString();
    int n =
      e.version() == 0
        ? db.update(
            "insert into item(id,owner,year,month,kind,content) values (?,?,?,?,?,?::jsonb) on conflict do nothing",
            id,
            owner,
            y,
            m,
            e.kind(),
            data
          )
        : db.update(
            "update item set content=?::jsonb,version=version+1 where owner=? and year=? and month=? and id=? and kind=? and deleted_at is null and version=?",
            data,
            owner,
            y,
            m,
            id,
            e.kind(),
            e.version()
          );
    if (n == 0) throw error(409);
    return e.version() + 1;
  }

  @DeleteMapping("/items/{id}")
  void remove(@PathVariable UUID id, HttpServletRequest r) {
    if (
      db.update(
        "update item set deleted_at=now(),version=version+1 where owner=? and id=? and deleted_at is null",
        access.owner(r),
        id
      ) == 0
    ) throw error(404);
  }

  @DeleteMapping("/boards/{y}/{m}")
  void removeBoard(
    @PathVariable int y,
    @PathVariable int m,
    HttpServletRequest r
  ) {
    if (
      db.update(
        "update board set deleted_at=now(),version=version+1 where owner=? and year=? and month=? and deleted_at is null",
        access.owner(r),
        y,
        m
      ) == 0
    ) throw error(404);
  }

  @GetMapping("/trash")
  List<Map<String, Object>> trash(HttpServletRequest r) {
    UUID u = access.owner(r);
    return read(
      "select null::uuid as id,'board' as kind,year,month,content::text,deleted_at from board where owner=? and deleted_at>now()-interval '7 days' union all select i.id,i.kind,i.year,i.month,i.content::text,i.deleted_at from item i join board b using(owner,year,month) where i.owner=? and i.deleted_at>now()-interval '7 days' and b.deleted_at is null order by deleted_at desc",
      u,
      u
    );
  }

  @PostMapping("/trash/items/{id}")
  void restore(@PathVariable UUID id, HttpServletRequest r) {
    if (
      db.update(
        "update item i set deleted_at=null,version=version+1 from board b where (i.owner,i.year,i.month)=(b.owner,b.year,b.month) and b.deleted_at is null and i.owner=? and i.id=? and i.deleted_at>now()-interval '7 days'",
        access.owner(r),
        id
      ) == 0
    ) throw error(404);
  }

  @PostMapping("/trash/boards/{y}/{m}")
  void restoreBoard(
    @PathVariable int y,
    @PathVariable int m,
    HttpServletRequest r
  ) {
    if (
      db.update(
        "update board set deleted_at=null,version=version+1 where owner=? and year=? and month=? and deleted_at>now()-interval '7 days'",
        access.owner(r),
        y,
        m
      ) == 0
    ) throw error(404);
  }

  @Scheduled(fixedDelay = 60000)
  @Transactional
  void purge() {
    db.update(
      "delete from item i using board b where (i.owner,i.year,i.month)=(b.owner,b.year,b.month) and b.deleted_at<=now()-interval '7 days'"
    );
    db.update("delete from item where deleted_at<=now()-interval '7 days'");
    db.update(
      "update board set deleted_at=null,content='{}',version=version+1 where deleted_at<=now()-interval '7 days'"
    );
  }
}
