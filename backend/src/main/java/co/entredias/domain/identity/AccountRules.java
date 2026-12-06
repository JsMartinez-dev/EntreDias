package co.entredias.domain.identity;

import static co.entredias.domain.Failure.Reason.INVALID_INPUT;

import co.entredias.domain.Failure;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class AccountRules {
  private AccountRules() {}

  public static String name(String value) {
    String name = value == null ? "" : value.strip();
    if (name.isEmpty() || name.codePointCount(0, name.length()) > 100)
      throw new Failure(INVALID_INPUT);
    return name;
  }

  public static String email(String value) {
    if (value == null || !value.matches("^[^\\s@]{1,100}@[^\\s@]{1,150}$"))
      throw new Failure(INVALID_INPUT);
    return value.toLowerCase(Locale.ROOT);
  }

  public static void password(String value, boolean creating) {
    if (value == null
        || value.getBytes(StandardCharsets.UTF_8).length > 72
        || (creating && value.length() < 10)) throw new Failure(INVALID_INPUT);
  }
}
