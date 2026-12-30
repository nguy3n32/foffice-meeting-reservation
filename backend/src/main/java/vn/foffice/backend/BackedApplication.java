package vn.foffice.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;
import vn.foffice.backend.access.AccessProperties;

import java.time.Clock;

@EnableConfigurationProperties(AccessProperties.class)
@SpringBootApplication
@EnableScheduling
@EnableJpaAuditing
public class BackedApplication {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    public static void main(String[] args) {
        SpringApplication.run(BackedApplication.class, args);
    }

}
