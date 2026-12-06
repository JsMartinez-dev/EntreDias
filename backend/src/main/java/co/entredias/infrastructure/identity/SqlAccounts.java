package co.entredias.infrastructure.identity;

import co.entredias.domain.identity.AccountRepository;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
record SqlAccounts(AccountsJpa jpa, JdbcTemplate db) implements AccountRepository {
  public Optional<Account> find(String email) {
    return jpa.findByEmail(email).map(AccountEntity::toDomain);
  }

  public boolean current(UUID id, int epoch) {
    return jpa.existsByIdAndEpoch(id, epoch);
  }

  public boolean create(
      UUID id, String name, String email, String passwordHash, String recoveryHash) {
    return db.update(
            """
            insert into account(id,name,email,password_hash,recovery_hash) values (?,?,?,?,?)
            on conflict(email) do nothing
            """,
            id,
            name,
            email,
            passwordHash,
            recoveryHash)
        == 1;
  }

  public boolean recover(
      String email, String previousHash, String passwordHash, String recoveryHash) {
    return db.update(
            """
            update account set password_hash=?, recovery_hash=?, epoch=epoch+1 where email=? and recovery_hash=?
            """,
            passwordHash,
            recoveryHash,
            email,
            previousHash)
        == 1;
  }
}
