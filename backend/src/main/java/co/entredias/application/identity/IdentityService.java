package co.entredias.application.identity;

import static co.entredias.application.identity.IdentityCases.*;
import static co.entredias.domain.Failure.Reason.*;

import co.entredias.domain.Failure;
import co.entredias.domain.identity.*;
import java.util.UUID;

public record IdentityService(AccountRepository accounts, Secrets secrets) implements Operations {
  public Registration register(String name, String email, String password) {
    name = AccountRules.name(name);
    email = AccountRules.email(email);
    AccountRules.password(password, true);
    UUID id = UUID.randomUUID();
    String recovery = secrets.newRecovery();
    if (!accounts.create(id, name, email, secrets.encode(password), secrets.digest(recovery)))
      throw new Failure(CONFLICT);
    return new Registration(new Identity(id, 0), recovery);
  }

  public Identity login(String email, String password) {
    AccountRules.password(password, false);
    var account = accounts.find(AccountRules.email(email));
    // Compare even for an unknown account so a lookup miss also incurs bcrypt work.
    boolean valid =
        secrets.matches(
            password, account.map(AccountRepository.Account::passwordHash).orElse(null));
    if (!valid || account.isEmpty()) throw new Failure(UNAUTHENTICATED);
    return new Identity(account.get().id(), account.get().epoch());
  }

  public String recover(String email, String password, String code) {
    email = AccountRules.email(email);
    AccountRules.password(password, true);
    if (code == null || code.length() != 72) throw new Failure(FORBIDDEN);
    String next = secrets.newRecovery();
    if (!accounts.recover(
        email, secrets.digest(code), secrets.encode(password), secrets.digest(next)))
      throw new Failure(FORBIDDEN);
    return next;
  }

  public void verify(Identity identity) {
    if (!accounts.current(identity.id(), identity.epoch())) throw new Failure(UNAUTHENTICATED);
  }
}
