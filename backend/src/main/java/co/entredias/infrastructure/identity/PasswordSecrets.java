package co.entredias.infrastructure.identity;

import co.entredias.application.identity.Secrets;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class PasswordSecrets implements Secrets {
  private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);
  private final String dummy = bcrypt.encode(UUID.randomUUID().toString());

  public String encode(String password) {
    return bcrypt.encode(password);
  }

  public boolean matches(String password, String hash) {
    return bcrypt.matches(password, hash == null ? dummy : hash);
  }

  public String newRecovery() {
    return UUID.randomUUID().toString() + UUID.randomUUID();
  }

  public String digest(String code) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
