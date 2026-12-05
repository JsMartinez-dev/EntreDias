package co.entredias;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling 
public class  Diario {

  public static void main(String[] args) {
    SpringApplication.run(Diario.class, args);
  }
}
