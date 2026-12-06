package co.entredias.application;

import java.util.function.Supplier;

public interface Transactions {
  <T> T execute(Supplier<T> work);

  default void run(Runnable work) {
    execute(
        () -> {
          work.run();
          return null;
        });
  }
}
