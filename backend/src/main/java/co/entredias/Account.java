package co.entredias;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@Entity
@Table(name = "account")
class Account {

  @Id
  private UUID id;

  private String email;
  private String passwordHash;
  private int epoch;

  UUID id() {
    return id;
  }

  String passwordHash() {
    return passwordHash;
  }

  int epoch() {
    return epoch;
  }
}

interface Accounts extends Repository<Account, UUID> {
  Optional<Account> findByEmail(String email);
}
