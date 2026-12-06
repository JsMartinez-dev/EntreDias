package co.entredias.infrastructure.identity;

import co.entredias.application.identity.AccessLimiter;
import co.entredias.domain.Failure;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
record AccessAttempts(JdbcTemplate db) implements AccessLimiter {
  public void check(String address) {
    int attempts =
        db.queryForObject(
            """
            insert into access_attempt values (?,1,now()) on conflict(address) do update set
            attempts=case when access_attempt.since<now()-interval '10 minutes' then 1 else access_attempt.attempts+1 end,
            since=case when access_attempt.since<now()-interval '10 minutes' then now() else access_attempt.since end
            returning attempts
            """,
            Integer.class,
            address);
    if (attempts > 40) throw new Failure(Failure.Reason.RATE_LIMITED);
  }

  @Scheduled(fixedDelay = 3600000)
  public void expire() {
    db.update("delete from access_attempt where since < now()-interval '10 minutes'");
  }
}
