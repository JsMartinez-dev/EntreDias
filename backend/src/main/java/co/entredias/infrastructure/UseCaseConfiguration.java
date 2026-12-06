package co.entredias.infrastructure;

import co.entredias.application.DatabaseHealth;
import co.entredias.application.Transactions;
import co.entredias.application.identity.*;
import co.entredias.application.journal.*;
import co.entredias.application.media.*;
import co.entredias.domain.identity.AccountRepository;
import co.entredias.domain.journal.JournalRepository;
import co.entredias.domain.media.MediaRepository;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class UseCaseConfiguration {
  @Bean
  DatabaseHealth databaseHealth(JdbcTemplate db) {
    return () -> db.queryForObject("select 1", Integer.class) == 1;
  }

  @Bean
  IdentityCases.Operations identity(AccountRepository accounts, Secrets secrets) {
    return new IdentityService(accounts, secrets);
  }

  @Bean
  JournalCases.Operations journal(
      JournalRepository journal, MediaReferences media, Transactions tx) {
    return new JournalService(journal, media, tx);
  }

  @Bean
  MediaCases.Operations media(MediaRepository media, ObjectStorage storage, Transactions tx,
      AudioCompressionPort audio) {
    return new MediaService(media, storage, tx, audio);
  }
}
