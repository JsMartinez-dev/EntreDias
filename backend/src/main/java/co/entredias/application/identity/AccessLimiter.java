package co.entredias.application.identity;

public interface AccessLimiter {
  void check(String address);
}
