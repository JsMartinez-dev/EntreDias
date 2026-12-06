package co.entredias;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.DriverManager;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

@EnabledIfEnvironmentVariable(named = "JOURNAL_DB_TESTS", matches = "true")
class SchemaUpgradeTest {
  @Test
  void upgradesAnExistingDiaryWithoutChangingItsIdentifiersOrContent() throws Exception {
    String url = System.getenv("DATABASE_URL");
    String user = System.getenv("DATABASE_USER");
    String password = System.getenv("DATABASE_PASSWORD");
    String schema = "test_upgrade_" + UUID.randomUUID().toString().replace("-", "");
    var config =
        Flyway.configure().dataSource(url, user, password).defaultSchema(schema).schemas(schema);
    try (var connection = DriverManager.getConnection(url, user, password)) {
      var db = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
      db.execute("create schema " + schema);
      try {
        config.target("3").load().migrate();
        connection.setSchema(schema);
        UUID owner = UUID.randomUUID(), id = UUID.randomUUID(), media = UUID.randomUUID();
        db.update(
            "insert into account(id,email,password_hash,recovery_hash) values (?,?,?,?)",
            owner,
            "legacy@example.test",
            "test",
            "test");
        db.update("insert into journal_year values (?,2022)", owner);
        db.update("insert into board(owner,year,month) values (?,2022,2)", owner);
        db.update(
            "insert into item(id,owner,year,month,kind,version,content) values"
                + " (?,?,2022,2,'entry',7,?::jsonb)",
            id,
            owner,
            "{\"title\":\"Recuerdo\"}");
        byte[] bytes = {1, 2, 3};
        db.update(
            "insert into media(id,owner,mime,size,bytes) values (?,?,'image/png',3,?)",
            media,
            owner,
            bytes);
        config.target("latest").load().migrate();
        assertEquals(
            "Recuerdo",
            db.queryForObject(
                "select content->>'title' from item where owner=? and id=? and version=7",
                String.class,
                owner,
                id));
        assertArrayEquals(
            bytes,
            db.queryForObject(
                "select bytes from media where owner=? and id=? and state='ready'",
                byte[].class,
                owner,
                media));
        assertEquals(0, db.queryForObject("select count(*) from spring_session", Integer.class));
      } finally {
        db.execute("drop schema " + schema + " cascade");
      }
    }
  }
}
