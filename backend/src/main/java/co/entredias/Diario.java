package co.entredias;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import co.entredias.application.journal.JournalCases.PurgeTrashUseCase;
import co.entredias.application.media.MediaCases.CollectMediaUseCase;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
public class Diario {

  @Configuration(proxyBeanMethods = false)
  @EnableScheduling
  @Profile("!maintenance")
  static class ScheduledMaintenance {}

  public static void main(String[] args) {
    if (java.util.Arrays.asList(args).contains("--maintenance")) {
      try (var app = new SpringApplicationBuilder(Diario.class).profiles("maintenance")
          .web(WebApplicationType.NONE).run(args)) {
        app.getBean(PurgeTrashUseCase.class).purgeTrash();
        app.getBean(CollectMediaUseCase.class).collect();
      }
      return;
    }
    SpringApplication.run(Diario.class, args);
  }
}
