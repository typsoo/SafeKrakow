package dev.safekrakow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SafeKrakowApplication {

  public static void main(String[] args) {
    SpringApplication.run(SafeKrakowApplication.class, args);
  }
}
