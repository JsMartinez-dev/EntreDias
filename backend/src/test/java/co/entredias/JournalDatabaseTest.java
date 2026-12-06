package co.entredias;

import static co.entredias.domain.journal.Journal.*;
import static org.junit.jupiter.api.Assertions.*;

import co.entredias.application.Transactions;
import co.entredias.application.identity.IdentityCases;
import co.entredias.application.journal.JournalCases;
import co.entredias.application.media.AudioCompressionPort;
import co.entredias.application.media.MediaCases;
import co.entredias.application.media.MediaService;
import co.entredias.application.media.ObjectStorage;
import co.entredias.domain.Failure;
import co.entredias.domain.media.MediaRepository;
import co.entredias.domain.media.MediaRepository.Key;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/** Flyway and the maintenance jobs operate only on this suite's new, isolated schema. */
@EnabledIfEnvironmentVariable(named = "JOURNAL_DB_TESTS", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class JournalDatabaseTest {
  private final String schema = "test_diario_" + UUID.randomUUID().toString().replace("-", "");
  private ConfigurableApplicationContext app;
  private JournalCases.Operations journal;
  private MediaCases.Operations media;
  private JdbcTemplate db;
  private BoardKey board;
  @TempDir Path temp;

  private void schemaStatement(String sql) throws Exception {
    try (var connection =
            DriverManager.getConnection(
                System.getenv("DATABASE_URL"),
                System.getenv("DATABASE_USER"),
                System.getenv("DATABASE_PASSWORD"));
        var statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  @BeforeAll
  void start() throws Exception {
    schemaStatement("create schema " + schema);
    app =
        new SpringApplicationBuilder(Diario.class)
            .web(WebApplicationType.NONE)
            .run(
                "--R2_BUCKET=",
                "--spring.datasource.hikari.schema=" + schema,
                "--spring.flyway.default-schema=" + schema,
                "--spring.jpa.properties.hibernate.default_schema=" + schema);
    journal = app.getBean(JournalCases.Operations.class);
    media = app.getBean(MediaCases.Operations.class);
    db = app.getBean(JdbcTemplate.class);
  }

  @AfterAll
  void stop() throws Exception {
    if (app != null) app.close();
    schemaStatement("drop schema " + schema + " cascade");
  }

  @BeforeEach
  void openDiary() {
    var account =
        app.getBean(IdentityCases.Operations.class)
            .register("Prueba", UUID.randomUUID() + "@example.test", "Clave-de-prueba");
    board = new BoardKey(account.identity().id(), 2030, 1);
    journal.createYear(board.owner(), board.year());
  }

  @Test
  void clearsOnlyTheSelectedMonthAndRejectsOldDrafts() {
    var nextMonth = new BoardKey(board.owner(), board.year(), 2);
    var item = UUID.randomUUID();
    var blocks = List.of(Map.of("type", "paragraph", "content", "Diario"));
    var content = Map.<String, Object>of("title", "Enero", "blocks", blocks, "reflectionText", "En calma");
    assertEquals(1, journal.editBoard(board, new Edit(0, null, content)));
    assertEquals(blocks, journal.board(board).content().get("blocks"));
    assertFalse(journal.board(board, true).content().containsKey("blocks"));
    journal.saveItem(board, item, new Edit(0, "goal", Map.of("title", "Leer")));
    journal.saveItem(nextMonth, UUID.randomUUID(), new Edit(0, "goal", Map.of("title", "Caminar")));
    journal.deleteItem(board.owner(), item);

    assertThrows(Failure.class, () -> journal.clearBoard(board, 0));
    journal.clearBoard(board, 1);
    Board empty = journal.board(board);
    assertEquals(Map.of(), empty.content());
    assertTrue(empty.items().isEmpty());
    assertEquals(1, empty.resetVersion());
    assertTrue(journal.trash(board.owner()).isEmpty());
    assertEquals(12, journal.months(board.owner(), board.year()).size());
    assertEquals(1, journal.board(nextMonth).items().size());

    assertThrows(Failure.class, () -> journal.clearBoard(board, 1));
    assertThrows(Failure.class, () -> journal.saveItem(board, item, new Edit(0, "goal", Map.of())));
    assertEquals(3, journal.editBoard(board, new Edit(empty.version(), null, Map.of("blocks", blocks), empty.resetVersion())));
  }

  @Test
  void purgeSkipsAMonthBeingRestoredAndOverviewPreservesTheFullEntry() throws Exception {
    var id = UUID.randomUUID();
    var entry = Map.<String,Object>of("title", "Recuerdo", "text", "Texto privado");
    journal.saveItem(board, id, new Edit(0,"entry",entry));
    assertEquals(Map.of("title","Recuerdo"),journal.board(board,true).items().getFirst().content());
    journal.deleteBoard(board);
    db.update("update board set deleted_at=now()-interval '8 days' where owner=? and year=? and month=?",
        board.owner(),board.year(),board.month());
    var restoring = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    try (var workers = Executors.newFixedThreadPool(2)) {
      var restore = workers.submit(() -> app.getBean(Transactions.class).run(() -> {
        // The purger's snapshot still sees the expired row while this writer holds its lock.
        db.update("update board set deleted_at=now()-interval '6 days' where owner=? and year=? and month=?",
            board.owner(),board.year(),board.month());
        journal.restoreBoard(board);
        restoring.countDown();
        try { if (!release.await(15,TimeUnit.SECONDS)) throw new AssertionError("Restore timed out"); }
        catch (InterruptedException e) { throw new IllegalStateException(e); }
      }));
      try {
        assertTrue(restoring.await(10,TimeUnit.SECONDS));
        workers.submit(journal::purgeTrash).get(10,TimeUnit.SECONDS);
      } finally { release.countDown(); }
      restore.get(10,TimeUnit.SECONDS);
    }
    assertEquals(entry,journal.board(board).items().getFirst().content());
  }

  @Test
  void concurrentEditorsCannotOverwriteTheSameRevision() throws Exception {
    var start = new CountDownLatch(1);
    Callable<String> writer =
        () -> {
          start.await();
          try {
            journal.editBoard(
                board, new Edit(0, null, Map.of("title", UUID.randomUUID().toString())));
            return "OK";
          } catch (Failure failure) {
            return failure.reason().name();
          }
        };
    try (var workers = Executors.newFixedThreadPool(2)) {
      var first = workers.submit(writer);
      var second = workers.submit(writer);
      start.countDown();
      assertEquals(
          Set.of("OK", "CONFLICT"),
          Set.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)));
    }
    assertEquals(1, journal.board(board).version());
  }

  @Test
  void storesOnlyTheChosenAudioFileAndPersistsOriginalAndFinalSizes() throws Exception {
    var source = temp.resolve("original.wav");
    byte[] wav = new byte[100];
    System.arraycopy("RIFF0000WAVE".getBytes(java.nio.charset.StandardCharsets.US_ASCII), 0, wav, 0, 12);
    Files.write(source, wav);
    var stored = new ArrayList<String>();
    var finishedFile = new java.util.concurrent.atomic.AtomicReference<Path>();
    ObjectStorage store = new ObjectStorage() {
      public boolean enabled() { return true; }
      public void put(Key key, String mime, Path file) {
        assertEquals("audio/ogg", mime);
        assertEquals(finishedFile.get(), file);
        try { stored.add(Files.readString(file)); }
        catch (java.io.IOException e) { throw new AssertionError(e); }
      }
      public URI location(Key key) { return URI.create("https://example.test/" + key.id()); }
      public void delete(Key key) { throw new AssertionError("Unexpected deletion"); }
    };
    var service = new MediaService(app.getBean(MediaRepository.class), store, app.getBean(Transactions.class),
        (input, output, format) -> {
          assertEquals(source, input);
          assertEquals(AudioCompressionPort.Format.OPUS, format);
          finishedFile.set(output);
          try { Files.writeString(output, "OggS-processed"); }
          catch (java.io.IOException e) { throw new AssertionError(e); }
          return new AudioCompressionPort.Result(output, "audio/ogg");
        });
    var result = service.upload(board.owner(), source, AudioCompressionPort.Format.OPUS);
    assertEquals(List.of("OggS-processed"), stored);
    assertFalse(Files.exists(finishedFile.get()));
    assertEquals(Map.of("mime", "audio/ogg", "size", 14, "original_size", 100, "state", "ready"),
        db.queryForMap("select mime,size,original_size,state from media where owner=? and id=?",
            board.owner(), result.id()));
    assertEquals("audio/ogg", service.read(board.owner(), result.id()).mime());
  }

  @Test
  void interruptedRemoteUploadIsInvisibleAndDeletionIsRetryable() throws Exception {
    class InterruptedStore implements ObjectStorage {
      Key object;
      boolean failDeletion = true;

      public boolean enabled() {
        return true;
      }

      public void put(Key key, String mime, Path file) {
        object = key;
        throw new Failure(Failure.Reason.STORAGE_UNAVAILABLE);
      }

      public URI location(Key key) {
        throw new AssertionError("Incomplete upload was exposed");
      }

      public void delete(Key key) {
        assertEquals(object, key);
        if (failDeletion) throw new Failure(Failure.Reason.STORAGE_UNAVAILABLE);
        object = null;
      }
    }
    var store = new InterruptedStore();
    var remote =
        new MediaService(
            app.getBean(MediaRepository.class), store, app.getBean(Transactions.class),
            (input, output, format) -> new AudioCompressionPort.Result(output, "audio/ogg"));
    var image = Files.write(temp.resolve("image"), new byte[] {
        (byte) 137, 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, 0
    });
    assertThrows(Failure.class, () -> remote.upload(board.owner(), image, AudioCompressionPort.Format.OPUS));
    var key = store.object;
    assertEquals(
        Failure.Reason.NOT_FOUND,
        assertThrows(Failure.class, () -> remote.read(key.owner(), key.id())).reason());
    db.update(
        "update media set created_at=now()-interval '2 hours' where owner=? and id=?",
        key.owner(),
        key.id());
    assertThrows(Failure.class, remote::collect);
    assertEquals(
        "deleting",
        db.queryForObject(
            "select state from media where owner=? and id=?", String.class, key.owner(), key.id()));
    store.failDeletion = false;
    remote.collect();
    assertNull(store.object);
    assertEquals(
        0,
        db.queryForObject(
            "select count(*) from media where owner=? and id=?",
            Integer.class,
            key.owner(),
            key.id()));
  }

  @Test
  void collectRetainsTrashUntilPurgeAndRemovesOnlyOrphans() throws Exception {
    byte[] image =
        Base64.getDecoder()
            .decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a8z8AAAAASUVORK5CYII=");
    UUID owner = board.owner();
    var file = Files.write(temp.resolve("picture"), image);
    UUID referenced = media.upload(owner, file, AudioCompressionPort.Format.OPUS).id();
    UUID orphan = media.upload(owner, file, AudioCompressionPort.Format.OPUS).id();
    var content =
        Map.<String, Object>of(
            "image", "/api/v1/media/" + referenced.toString().toUpperCase(Locale.ROOT));
    journal.saveItem(board, UUID.randomUUID(), new Edit(0, "photo", content));
    journal.deleteBoard(board);
    db.update("update media set created_at=now()-interval '9 days' where owner=?", owner);
    media.collect();
    try (var stream = media.read(owner, referenced).content().get()) {
      assertArrayEquals(image, stream.readAllBytes());
    }
    assertEquals(
        Failure.Reason.NOT_FOUND,
        assertThrows(Failure.class, () -> media.read(owner, orphan)).reason());
    journal.restoreBoard(board);
    assertEquals(1, journal.board(board).items().size());
    journal.deleteBoard(board);
    db.update(
        "update board set deleted_at=now()-interval '8 days' where owner=? and year=? and month=?",
        owner,
        board.year(),
        board.month());
    journal.purgeTrash();
    assertTrue(journal.board(board).items().isEmpty());
    assertEquals(12, journal.months(owner, 2030).size());
    media.collect();
    assertEquals(
        Failure.Reason.NOT_FOUND,
        assertThrows(Failure.class, () -> media.read(owner, referenced)).reason());
  }
}
