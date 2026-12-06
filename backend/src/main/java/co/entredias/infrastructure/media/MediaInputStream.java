package co.entredias.infrastructure.media;

import co.entredias.domain.media.MediaRepository.Key;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;

/** A seek by the HTTP range converter advances the offset without fetching skipped bytes. */
final class MediaInputStream extends InputStream {
  private static final int CHUNK = 128 * 1024;
  private final JdbcTemplate db;
  private final Key key;
  private final int size;
  private int position;
  private int start;
  private byte[] chunk = new byte[0];

  MediaInputStream(JdbcTemplate db, Key key, int size) {
    this.db = db;
    this.key = key;
    this.size = size;
  }

  @Override public long skip(long bytes) {
    int skipped = (int) Math.min(Math.max(bytes, 0), size - position);
    position += skipped;
    return skipped;
  }

  private void refill() throws IOException {
    if (position < start + chunk.length) return;
    start = position;
    chunk = db.query("""
        select substring(bytes from ? for ?) from media
        where owner=? and id=? and state='ready'
        """, rs -> rs.next() ? rs.getBytes(1) : null,
        start + 1, Math.min(CHUNK, size - start), key.owner(), key.id());
    if (chunk == null || chunk.length == 0) throw new EOFException("Media no longer available");
  }

  @Override public int read() throws IOException {
    if (position >= size) return -1;
    refill();
    return chunk[position++ - start] & 255;
  }

  @Override public int read(byte[] target, int offset, int count) throws IOException {
    Objects.checkFromIndexSize(offset, count, target.length);
    if (count == 0) return 0;
    if (position >= size) return -1;
    refill();
    int copied = Math.min(count, start + chunk.length - position);
    System.arraycopy(chunk, position - start, target, offset, copied);
    position += copied;
    return copied;
  }
}
