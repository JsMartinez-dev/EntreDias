package co.entredias.infrastructure.identity;

import java.util.*;
import org.springframework.data.repository.Repository;

interface AccountsJpa extends Repository<AccountEntity, UUID> {
  Optional<AccountEntity> findByEmail(String email);

  boolean existsByIdAndEpoch(UUID id, int epoch);
}
