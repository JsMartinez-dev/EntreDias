package co.entredias.application.journal;

import static co.entredias.domain.journal.Journal.*;

import java.util.*;

public final class JournalCases {
  private JournalCases() {}

  public interface ListYearsUseCase {
    List<Integer> years(UUID owner);
  }

  public interface CreateYearUseCase {
    void createYear(UUID owner, int year);
  }

  public interface ListMonthsUseCase {
    List<Month> months(UUID owner, int year);
  }

  public interface ReadBoardUseCase {
    Board board(BoardKey key, boolean overview);
    default Board board(BoardKey key) { return board(key, false); }
  }

  public interface EditBoardUseCase {
    long editBoard(BoardKey key, Edit edit);
  }

  public interface SaveItemUseCase {
    long saveItem(BoardKey key, UUID id, Edit edit);
  }

  public interface DeleteItemUseCase {
    void deleteItem(UUID owner, UUID id);
  }

  public interface DeleteBoardUseCase {
    void deleteBoard(BoardKey key);
  }

  public interface ClearBoardUseCase {
    void clearBoard(BoardKey key, long version);
  }

  public interface ListTrashUseCase {
    List<Trashed> trash(UUID owner);
  }

  public interface RestoreItemUseCase {
    void restoreItem(UUID owner, UUID id);
  }

  public interface RestoreBoardUseCase {
    void restoreBoard(BoardKey key);
  }

  public interface PurgeTrashUseCase {
    void purgeTrash();
  }

  public interface Operations
      extends ListYearsUseCase,
          CreateYearUseCase,
          ListMonthsUseCase,
          ReadBoardUseCase,
          EditBoardUseCase,
          SaveItemUseCase,
          DeleteItemUseCase,
          DeleteBoardUseCase,
          ClearBoardUseCase,
          ListTrashUseCase,
          RestoreItemUseCase,
          RestoreBoardUseCase,
          PurgeTrashUseCase {}
}
