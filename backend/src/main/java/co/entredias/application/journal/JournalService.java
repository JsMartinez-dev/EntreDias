package co.entredias.application.journal;

import static co.entredias.domain.Failure.Reason.*;
import static co.entredias.domain.journal.Journal.*;

import co.entredias.application.Transactions;
import co.entredias.domain.Failure;
import co.entredias.domain.journal.*;
import java.util.*;

public record JournalService(JournalRepository repo, MediaReferences media, Transactions tx)
    implements JournalCases.Operations {
  public List<Integer> years(UUID owner) {
    return repo.years(owner);
  }

  public void createYear(UUID owner, int year) {
    requireYear(year);
    tx.run(
        () -> {
          if (!repo.createYear(owner, year)) throw new Failure(CONFLICT);
        });
  }

  public List<Month> months(UUID owner, int year) {
    requireYear(year);
    return repo.months(owner, year);
  }

  public Board board(BoardKey key, boolean overview) {
    return tx.execute(
        () -> {
          require(repo.lockActive(key, false));
          return repo.board(key, overview);
        });
  }

  private void check(BoardKey key, Edit edit, boolean item) {
    require(repo.lockActive(key, !item));
    if (edit.resetVersion() != repo.resetVersion(key)) throw new Failure(CONFLICT);
    for (var ref : ContentRules.references(key, edit, item))
      if (!media.lockOwned(key.owner(), ref)) throw new Failure(INVALID_INPUT);
  }

  public long editBoard(BoardKey key, Edit edit) {
    return tx.execute(
        () -> {
          check(key, edit, false);
          if (!repo.editBoard(key, edit)) throw new Failure(CONFLICT);
          return edit.version() + 1;
        });
  }

  public long saveItem(BoardKey key, UUID id, Edit edit) {
    return tx.execute(
        () -> {
          check(key, edit, true);
          if (!repo.saveItem(key, id, edit)) {
            if (edit.version() > 0) require(repo.activeItem(key, id));
            throw new Failure(CONFLICT);
          }
          return edit.version() + 1;
        });
  }

  private void lockParent(UUID owner, UUID id) {
    var key = repo.monthOf(owner, id).orElseThrow(() -> new Failure(NOT_FOUND));
    require(repo.lockActive(key, false));
  }

  public void deleteItem(UUID owner, UUID id) {
    tx.run(
        () -> {
          lockParent(owner, id);
          require(repo.deleteItem(owner, id));
        });
  }

  public void deleteBoard(BoardKey key) {
    require(repo.deleteBoard(key));
  }

  public void clearBoard(BoardKey key, long version) {
    tx.run(() -> {
      require(repo.lockActive(key, true));
      if (!repo.clearBoard(key, version)) throw new Failure(CONFLICT);
    });
  }

  public List<Trashed> trash(UUID owner) {
    return repo.trash(owner);
  }

  public void restoreItem(UUID owner, UUID id) {
    tx.run(
        () -> {
          lockParent(owner, id);
          require(repo.restoreItem(owner, id));
        });
  }

  public void restoreBoard(BoardKey key) {
    require(repo.restoreBoard(key));
  }

  public void purgeTrash() {
    tx.run(repo::purgeTrash);
  }

  private static void require(boolean found) {
    if (!found) throw new Failure(NOT_FOUND);
  }
}
