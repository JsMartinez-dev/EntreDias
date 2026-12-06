package co.entredias.infrastructure;

import co.entredias.application.journal.JournalCases.PurgeTrashUseCase;
import co.entredias.application.media.MediaCases.CollectMediaUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
record Maintenance(PurgeTrashUseCase trash, CollectMediaUseCase media) {
  @Scheduled(fixedDelay = 60000)
  public void purge() {
    trash.purgeTrash();
  }

  @Scheduled(fixedDelay = 3600000)
  public void collect() {
    media.collect();
  }
}
