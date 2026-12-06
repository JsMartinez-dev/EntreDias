package co.entredias.infrastructure.journal;

import static co.entredias.domain.journal.Journal.*;

import co.entredias.domain.journal.JournalRepository;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Component
record SqlJournal(JdbcTemplate db, ObjectMapper json) implements JournalRepository {
  private static final TypeReference<Map<String, Object>> CONTENT = new TypeReference<>() {};

  private Map<String, Object> content(ResultSet row) throws SQLException {
    try {
      return json.readValue(row.getString("content"), CONTENT);
    } catch (JacksonException e) {
      throw new SQLException("Invalid stored document", e);
    }
  }

  private String encode(Map<String, Object> value) {
    try {
      return json.writeValueAsString(value);
    } catch (JacksonException e) {
      throw new IllegalArgumentException(e);
    }
  }

  private Instant deleted(ResultSet row) throws SQLException {
    var time = row.getTimestamp("deleted_at");
    return time == null ? null : time.toInstant();
  }

  public List<Integer> years(UUID owner) {
    return db.queryForList(
        "select year from journal_year where owner=? order by year desc", Integer.class, owner);
  }

  public boolean createYear(UUID owner, int year) {
    if (db.update(
            "insert into journal_year(owner,year) values (?,?) on conflict do nothing", owner, year)
        == 0) return false;
    db.update("insert into board(owner,year,month) select ?,?,generate_series(1,12)", owner, year);
    return true;
  }

  public List<Month> months(UUID owner, int year) {
    return db.query(
        "select month,content - 'blocks' as content,deleted_at from board where owner=? and year=? order by month",
        (r, n) -> new Month(r.getInt("month"), content(r), deleted(r)),
        owner,
        year);
  }

  public boolean lockActive(BoardKey k, boolean editingBoard) {
    String sql = "select 1 from board where owner=? and year=? and month=? and deleted_at is null";
    return !db.queryForList(
            sql + (editingBoard ? " for update" : " for share"),
            Integer.class,
            k.owner(),
            k.year(),
            k.month())
        .isEmpty();
  }

  public Board board(BoardKey k, boolean overview) {
    var items =
        db.query(
            """
            select id,kind,version,
              case when ? and kind in ('entry','page')
                then jsonb_strip_nulls(jsonb_build_object('title',content->'title'))
                else content end as content
            from item where owner=? and year=? and month=?
            and deleted_at is null order by created_at desc,id
            """,
            (r, n) ->
                new Item(
                    r.getObject("id", UUID.class),
                    r.getString("kind"),
                    r.getLong("version"),
                    content(r)),
            overview,
            k.owner(),
            k.year(),
            k.month());
    return db.queryForObject(
        """
        select version,reset_version,case when ? then content - 'blocks' else content end as content
        from board where owner=? and year=? and month=?
        """,
        (r, n) -> new Board(r.getLong("version"), r.getLong("reset_version"), content(r), items),
        overview,
        k.owner(),
        k.year(),
        k.month());
  }

  public boolean editBoard(BoardKey k, Edit edit) {
    return db.update(
            """
            update board set version=version+1,content=?::jsonb where owner=? and year=? and month=?
            and version=? and deleted_at is null
            """,
            encode(edit.content()),
            k.owner(),
            k.year(),
            k.month(),
            edit.version())
        == 1;
  }

  public boolean saveItem(BoardKey k, UUID id, Edit edit) {
    String content = encode(edit.content());
    if (edit.version() == 0)
      return db.update(
              """
              insert into item(owner,year,month,id,kind,content) values (?,?,?,?,?,?::jsonb) on conflict do nothing
              """,
              k.owner(),
              k.year(),
              k.month(),
              id,
              edit.kind(),
              content)
          == 1;
    return db.update(
            """
            update item set content=?::jsonb, version=version+1 where owner=? and year=? and month=? and id=?
            and kind=? and deleted_at is null and version=?
            """,
            content,
            k.owner(),
            k.year(),
            k.month(),
            id,
            edit.kind(),
            edit.version())
        == 1;
  }

  public Optional<BoardKey> monthOf(UUID owner, UUID id) {
    return db
        .query(
            "select year,month from item where owner=? and id=?",
            (r, n) -> new BoardKey(owner, r.getInt("year"), r.getInt("month")),
            owner,
            id)
        .stream()
        .findFirst();
  }

  public boolean activeItem(BoardKey k, UUID id) {
    return db.queryForObject(
        """
        select exists(select from item where owner=? and year=? and month=? and id=? and deleted_at is null)
        """,
        Boolean.class,
        k.owner(),
        k.year(),
        k.month(),
        id);
  }

  public boolean deleteItem(UUID owner, UUID id) {
    return db.update(
            "update item set deleted_at=now(),version=version+1 where owner=? and id=? and"
                + " deleted_at is null",
            owner,
            id)
        == 1;
  }

  public boolean deleteBoard(BoardKey k) {
    return db.update(
            """
            update board set deleted_at=now(),version=version+1 where owner=? and year=? and month=? and deleted_at is null
            """,
            k.owner(),
            k.year(),
            k.month())
        == 1;
  }

  public long resetVersion(BoardKey k) {
    return db.queryForObject(
        "select reset_version from board where owner=? and year=? and month=?",
        Long.class, k.owner(), k.year(), k.month());
  }

  public boolean clearBoard(BoardKey k, long version) {
    if (db.update("""
        update board set content='{}',version=version+1,reset_version=reset_version+1
        where owner=? and year=? and month=? and version=?
        """, k.owner(), k.year(), k.month(), version) == 0) return false;
    db.update("delete from item where owner=? and year=? and month=?", k.owner(), k.year(), k.month());
    return true;
  }

  public List<Trashed> trash(UUID owner) {
    return db.query(
        """
        select null::uuid as id,'board' as kind,year,month,content,deleted_at from board
        where owner=? and deleted_at>now()-interval '7 days'
        union all select i.id,i.kind,i.year,i.month,i.content,i.deleted_at from item i join board b using(owner,year,month)
        where i.owner=? and i.deleted_at>now()-interval '7 days' and b.deleted_at is null order by deleted_at desc
        """,
        (r, n) ->
            new Trashed(
                r.getObject("id", UUID.class),
                r.getString("kind"),
                r.getInt("year"),
                r.getInt("month"),
                content(r),
                deleted(r)),
        owner,
        owner);
  }

  public boolean restoreItem(UUID owner, UUID id) {
    return db.update(
            """
            update item set deleted_at=null,version=version+1 where owner=? and id=? and deleted_at>now()-interval '7 days'
            """,
            owner,
            id)
        == 1;
  }

  public boolean restoreBoard(BoardKey k) {
    return db.update(
            """
            update board set deleted_at=null,version=version+1 where owner=? and year=? and month=? and deleted_at>now()-interval '7 days'
            """,
            k.owner(),
            k.year(),
            k.month())
        == 1;
  }

  public void purgeTrash() {
    var expired =
        db.query(
            """
            select owner,year,month from board where deleted_at<=now()-interval '7 days'
            order by deleted_at limit 100 for update skip locked
            """,
            (r, n) ->
                new BoardKey(
                    r.getObject("owner", UUID.class), r.getInt("year"), r.getInt("month")));
    for (var k : expired) {
      db.update(
          "delete from item where owner=? and year=? and month=?", k.owner(), k.year(), k.month());
      db.update(
          "update board set deleted_at=null,content='{}',version=version+1,reset_version=reset_version+1 where owner=? and year=?"
              + " and month=?",
          k.owner(),
          k.year(),
          k.month());
    }
    db.update("delete from item where deleted_at<=now()-interval '7 days'");
  }
}
