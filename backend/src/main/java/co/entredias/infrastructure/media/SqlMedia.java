package co.entredias.infrastructure.media;

import co.entredias.application.journal.MediaReferences;
import co.entredias.domain.Failure;
import co.entredias.domain.journal.ContentRules.Reference;
import co.entredias.domain.media.MediaRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Types;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
record SqlMedia(JdbcTemplate db) implements MediaRepository, MediaReferences {
  private static final String UNUSED =
      """
      not exists(select from item i where i.owner=m.owner and journal_document_ids(i.content) @> array[m.id])
      and not exists(select from board b where b.owner=m.owner and journal_document_ids(b.content) @> array[m.id])
      """;

  public boolean lockOwned(UUID owner, Reference ref) {
    return !db.queryForList(
            """
            select 1 from media where owner=? and id=? and state='ready' and mime like ? for share
            """,
            Integer.class,
            owner,
            ref.id(),
            ref.mimePrefix() + "%")
        .isEmpty();
  }

  public long lockQuota(UUID owner) {
    db.queryForObject("select id from account where id=? for update", UUID.class, owner);
    return db.queryForObject(
        "select coalesce(sum(size),0) from media where owner=?", Long.class, owner);
  }

  public void reserve(Key k, String mime, int size, int originalSize, Path localFile) {
    try (InputStream stream = localFile == null ? null : Files.newInputStream(localFile)) {
      db.update("""
          insert into media(owner,id,mime,size,original_size,bytes,state) values (?,?,?,?,?,?,?)
          """, statement -> {
        statement.setObject(1, k.owner());
        statement.setObject(2, k.id());
        statement.setString(3, mime);
        statement.setInt(4, size);
        statement.setInt(5, originalSize);
        if (stream == null) statement.setNull(6, Types.BINARY);
        else statement.setBinaryStream(6, stream, size);
        statement.setString(7, stream == null ? "uploading" : "ready");
      });
    } catch (IOException ex) {
      throw new Failure(Failure.Reason.STORAGE_UNAVAILABLE);
    }
  }

  public boolean lockUpload(Key k) {
    return !db.queryForList(
            "select 1 from media where owner=? and id=? and state='uploading' for update",
            Integer.class,
            k.owner(),
            k.id())
        .isEmpty();
  }

  public void publish(Key k) {
    db.update("update media set state='ready' where owner=? and id=?", k.owner(), k.id());
  }

  public Optional<File> read(Key k) {
    return db
        .query(
            "select mime,size,bytes is null as remote from media where owner=? and id=? and state='ready'",
            (r, n) -> {
              int size = r.getInt("size");
              return new File(r.getString("mime"), size, r.getBoolean("remote") ? null :
                  () -> new MediaInputStream(db, k, size));
            },
            k.owner(),
            k.id())
        .stream()
        .findFirst();
  }

  public List<Key> lockCandidates(boolean remoteEnabled) {
    return keys(
        """
        select owner,id from media m where state<>'deleting' and (? or bytes is not null)
        and ((state='ready' and created_at<now()-interval '8 days')
        or (state='uploading' and created_at<now()-interval '1 hour')) and
        """
            + UNUSED
            + " order by created_at limit 100 for update skip locked",
        remoteEnabled);
  }

  public void retireIfUnreferenced(Key k) {
    // A fresh READ COMMITTED snapshot sees references committed before the row lock was acquired.
    db.update(
        "update media m set state='deleting' where owner=? and id=? and " + UNUSED,
        k.owner(),
        k.id());
  }

  public List<Key> lockRetired(boolean remoteEnabled) {
    return keys(
        """
        select owner,id from media where state='deleting' and (? or bytes is not null)
        order by created_at limit 100 for update skip locked
        """,
        remoteEnabled);
  }

  private List<Key> keys(String sql, boolean remoteEnabled) {
    return db.query(
        sql,
        (r, n) -> new Key(r.getObject("owner", UUID.class), r.getObject("id", UUID.class)),
        remoteEnabled);
  }

  public boolean remote(Key k) {
    return db.queryForObject(
        "select bytes is null from media where owner=? and id=?", Boolean.class, k.owner(), k.id());
  }

  public void remove(Key k) {
    db.update("delete from media where owner=? and id=? and state='deleting'", k.owner(), k.id());
  }
}
