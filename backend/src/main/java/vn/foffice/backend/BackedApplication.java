package vn.foffice.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class BackedApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackedApplication.class, args);
    }

}
