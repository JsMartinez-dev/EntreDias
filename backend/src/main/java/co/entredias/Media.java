package co.entredias;

import static co.entredias.Access.error;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@RestController
@RequestMapping("/api/v1/media")
class Media {

  private final JdbcTemplate db;
  private final Access access;
  private final S3Client storage;
  private final S3Presigner signer;
  private final String bucket = System.getenv("R2_BUCKET");

  Media(JdbcTemplate db, Access access) {
    this.db = db;
    this.access = access;
    storage =
      bucket == null
        ? null
        : S3Client.builder()
            .region(Region.of("auto"))
            .forcePathStyle(true)
            .endpointOverride(URI.create(System.getenv("R2_ENDPOINT")))
            .build();
    signer =
      bucket == null
        ? null
        : S3Presigner.builder()
            .region(Region.of("auto"))
            .endpointOverride(URI.create(System.getenv("R2_ENDPOINT")))
            .serviceConfiguration(
              S3Configuration.builder().pathStyleAccessEnabled(true).build()
            )
            .build();
  }

  static boolean starts(byte[] b, int... prefix) {
    if (b.length < prefix.length) return false;
    for (int i = 0; i < prefix.length; i++) if (
      (b[i] & 255) != prefix[i]
    ) return false;
    return true;
  }

  String type(byte[] bytes) {
    if (bytes.length < 12) throw error(422);
    String tag = new String(bytes, 0, 12, StandardCharsets.ISO_8859_1);
    if (starts(bytes, 255, 216, 255)) return "image/jpeg";
    if (starts(bytes, 137, 80, 78, 71, 13, 10, 26, 10)) return "image/png";
    if (tag.startsWith("RIFF") && tag.endsWith("WEBP")) return "image/webp";
    if (tag.startsWith("RIFF") && tag.endsWith("WAVE")) return "audio/wav";
    if (tag.startsWith("OggS")) return "audio/ogg";
    if (
      tag.startsWith("ID3") ||
      ((bytes[0] & 255) == 255 && (bytes[1] & 224) == 224)
    ) return "audio/mpeg";
    throw error(415);
  }

  @PostMapping
  @Transactional
  Map<String, String> upload(
    @RequestParam MultipartFile file,
    HttpServletRequest r
  ) throws Exception {
    UUID u = access.owner(r);
    db.queryForList("select id from account where id=? for update", u);
    long used = db.queryForObject(
      "select coalesce(sum(size),0) from media where owner=?",
      Long.class,
      u
    );
    if (used + file.getSize() > 512L * 1024 * 1024) throw error(413);
    byte[] bytes = file.getBytes();
    String mime = type(bytes);
    UUID id = UUID.randomUUID();
    if (
      mime.startsWith("image") && bytes.length > 10 * 1024 * 1024
    ) throw error(413);
    db.update(
      "insert into media(id,owner,mime,size,bytes) values (?,?,?,?,?)",
      id,
      u,
      mime,
      bytes.length,
      storage == null ? bytes : null
    );
    if (storage != null) storage.putObject(
      b ->
        b
          .bucket(bucket)
          .key(u + "/" + id)
          .contentType(mime),
      RequestBody.fromBytes(bytes)
    );
    return Map.of(
      "id",
      id.toString(),
      "url",
      "/api/v1/media/" + id,
      "type",
      mime
    );
  }

  @GetMapping("/{id}")
  ResponseEntity<Resource> get(@PathVariable UUID id, HttpServletRequest r) {
    UUID u = access.owner(r);
    var rows = db.queryForList(
      "select mime,bytes from media where id=? and owner=?",
      id,
      u
    );
    if (rows.isEmpty()) throw error(404);
    var row = rows.get(0);
    byte[] data = (byte[]) row.get("bytes");
    if (data == null) {
      if (storage == null) throw error(503);
      var url = signer
        .presignGetObject(b ->
          b
            .signatureDuration(Duration.ofMinutes(5))
            .getObjectRequest(q -> q.bucket(bucket).key(u + "/" + id))
        )
        .url();
      return ResponseEntity.status(HttpStatus.TEMPORARY_REDIRECT)
        .location(URI.create(url.toString()))
        .build();
    }
    return ResponseEntity.ok()
      .contentType(MediaType.parseMediaType((String) row.get("mime")))
      .body(new ByteArrayResource(data));
  }

  @Scheduled(fixedDelay = 3600000)
  @Transactional
  void collect() {
    var rows = db.queryForList(
      "select m.id,m.owner,m.bytes is null as remote from media m where created_at<now()-interval '8 days' and not exists(select from item i where i.owner=m.owner and strpos(i.content::text,m.id::text)>0) and not exists(select from board b where b.owner=m.owner and strpos(b.content::text,m.id::text)>0) limit 100 for update skip locked"
    );
    for (var row : rows) {
      if (Boolean.TRUE.equals(row.get("remote"))) {
        if (storage == null) continue;
        storage.deleteObject(b ->
          b.bucket(bucket).key(row.get("owner") + "/" + row.get("id"))
        );
      }
      db.update("delete from media where id=?", row.get("id"));
    }
  }
}
