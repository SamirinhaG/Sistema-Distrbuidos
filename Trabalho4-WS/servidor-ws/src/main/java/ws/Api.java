package ws;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Api {
  public static void main(String[] args) {
    SpringApplication app = new SpringApplication(Api.class);
    app.run(args);
    System.out.println(
        "API Biblioteca: http://0.0.0.0:"
            + System.getProperty("server.port", "8080")
            + " (use IP desta mÃ¡quina)");
  }

  @Bean
  Biblioteca biblioteca() {
    return new Biblioteca();
  }

  @Bean
  Grupo grupo() {
    return new Grupo();
  }

  @Bean
  RequestIdFilter requestIdFilter() {
    return new RequestIdFilter();
  }
}
