package co.entredias.application.journal;

import co.entredias.domain.journal.ContentRules.Reference;
import java.util.UUID;

public interface MediaReferences {
  boolean lockOwned(UUID owner, Reference reference);
}
