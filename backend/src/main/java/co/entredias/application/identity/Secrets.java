package co.entredias.application.identity;

public interface Secrets {
  String encode(String password);

  boolean matches(String password, String encoded);

  String newRecovery();

  String digest(String code);
}
