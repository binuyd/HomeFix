package lk.homefix;

import lk.homefix.config.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Application entry point for the HomeFix modular monolith.
 *
 * <p>Starts the Spring Boot API and feature-module component scan from the shared
 * {@code lk.homefix} package root.</p>
 */
@SpringBootApplication
@EnableConfigurationProperties(StorageProperties.class)
public class HomeFixApplication {

    /**
     * Starts the HomeFix Spring application.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(HomeFixApplication.class, args);
    }
}
