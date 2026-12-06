package co.entredias.domain.journal;

import static co.entredias.domain.journal.Journal.*;

import java.util.*;

public interface JournalRepository {
  List<Integer> years(UUID owner);

  boolean createYear(UUID owner, int year);

  List<Month> months(UUID owner, int year);

  boolean lockActive(BoardKey key, boolean editingBoard);

  Board board(BoardKey key, boolean overview);

  boolean editBoard(BoardKey key, Edit edit);

  boolean saveItem(BoardKey key, UUID id, Edit edit);

  Optional<BoardKey> monthOf(UUID owner, UUID item);

  boolean activeItem(BoardKey key, UUID item);

  boolean deleteItem(UUID owner, UUID id);

  boolean deleteBoard(BoardKey key);

  long resetVersion(BoardKey key);

  boolean clearBoard(BoardKey key, long version);

  List<Trashed> trash(UUID owner);

  boolean restoreItem(UUID owner, UUID id);

  boolean restoreBoard(BoardKey key);

  void purgeTrash();
}
