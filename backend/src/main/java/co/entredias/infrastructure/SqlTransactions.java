package co.entredias.infrastructure;

import co.entredias.application.Transactions;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
record SqlTransactions(TransactionTemplate template) implements Transactions {
  public <T> T execute(Supplier<T> work) {
    return template.execute(status -> work.get());
  }
}
