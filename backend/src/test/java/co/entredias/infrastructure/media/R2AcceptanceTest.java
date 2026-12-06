package co.entredias.infrastructure.media;

import static org.junit.jupiter.api.Assertions.*;
import co.entredias.domain.media.MediaRepository.Key;
import java.net.http.*;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Explicit opt-in. Use two disposable private buckets and the SDK's environment credentials. */
@EnabledIfEnvironmentVariable(named = "VALA_TEST_R2_BUCKET", matches = ".+")
class R2AcceptanceTest {
  @Test void privateObjectSupportsRangeAndCanBeRestoredFromAnotherBucket() throws Exception {
    String sourceBucket = System.getenv("VALA_TEST_R2_BUCKET");
    String backupBucket = System.getenv("VALA_TEST_R2_BACKUP_BUCKET");
    String endpoint = System.getenv("R2_ENDPOINT");
    assertNotNull(endpoint);
    assertNotNull(backupBucket);
    assertNotEquals(sourceBucket, backupBucket);
    var source = new R2Storage(sourceBucket, endpoint, "", "");
    var backup = new R2Storage(backupBucket, endpoint, "", "");
    var client = HttpClient.newHttpClient();
    var key = new Key(UUID.randomUUID(), UUID.randomUUID());
    byte[] original = "Vala acceptance fixture".getBytes(java.nio.charset.StandardCharsets.UTF_8);
    try {
      source.put(key, "application/octet-stream", original);
      var signed = source.location(key);
      assertTrue(signed.getRawQuery().contains("X-Amz-Expires=300"));
      var anonymous = client.send(HttpRequest.newBuilder(new java.net.URI(signed.getScheme(), signed.getAuthority(),
          signed.getPath(), null, null)).GET().build(), HttpResponse.BodyHandlers.discarding());
      assertTrue(anonymous.statusCode() == 401 || anonymous.statusCode() == 403 || anonymous.statusCode() == 404);
      var range = client.send(HttpRequest.newBuilder(signed).header("Range","bytes=3-8").build(),
          HttpResponse.BodyHandlers.ofByteArray());
      assertEquals(206,range.statusCode());
      assertArrayEquals(Arrays.copyOfRange(original,3,9),range.body());
      backup.put(key, "application/octet-stream", read(client, source, key));
      assertArrayEquals(original, read(client, backup, key));
      source.delete(key);
      source.put(key, "application/octet-stream", read(client, backup, key));
      assertArrayEquals(original, read(client, source, key));
    } finally {
      try { source.delete(key); } finally {
        try { backup.delete(key); } finally { source.close(); backup.close(); }
      }
    }
  }
  private byte[] read(HttpClient client, R2Storage store, Key key) throws Exception {
    var response = client.send(HttpRequest.newBuilder(store.location(key)).GET().build(),
        HttpResponse.BodyHandlers.ofByteArray());
    assertEquals(200, response.statusCode());
    return response.body();
  }
}
