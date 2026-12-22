package se.kimmoritz.hvac.controller;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HvacControllerApplication {
    public static void main(String[] args) throws IOException {
        String dbPath = System.getenv().getOrDefault("DB_PATH", "./data/hvac-controller.db");
        Path parent = Path.of(dbPath).toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        SpringApplication.run(HvacControllerApplication.class, args);
    }
}
