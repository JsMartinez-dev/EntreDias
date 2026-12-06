package co.entredias.application.identity;

import java.util.UUID;

public final class IdentityCases {
  private IdentityCases() {}

  public record Identity(UUID id, int epoch) {}

  public record Registration(Identity identity, String recovery) {}

  public interface RegisterUseCase {
    Registration register(String name, String email, String password);
  }

  public interface LoginUseCase {
    Identity login(String email, String password);
  }

  public interface RecoverUseCase {
    String recover(String email, String password, String code);
  }

  public interface VerifySessionUseCase {
    void verify(Identity identity);
  }

  public interface Operations
      extends RegisterUseCase, LoginUseCase, RecoverUseCase, VerifySessionUseCase {}
}
