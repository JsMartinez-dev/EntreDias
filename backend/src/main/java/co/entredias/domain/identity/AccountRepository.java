package co.entredias.domain.identity;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository {
  record Account(UUID id, String passwordHash, int epoch) {}

  Optional<Account> find(String email);

  boolean create(UUID id, String name, String email, String passwordHash, String recoveryHash);

  boolean recover(String email, String previousHash, String passwordHash, String recoveryHash);

  boolean current(UUID id, int epoch);
}
