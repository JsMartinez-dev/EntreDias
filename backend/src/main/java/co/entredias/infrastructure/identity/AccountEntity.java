package co.entredias.infrastructure.identity;

import co.entredias.domain.identity.AccountRepository.Account;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "account")
public class AccountEntity {
  @Id private UUID id;
  private String email;
  private String passwordHash;
  private int epoch;

  Account toDomain() {
    return new Account(id, passwordHash, epoch);
  }
}
