package com.hireperch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HirePerchApplication {

  public static void main(String[] args) {
    SpringApplication.run(HirePerchApplication.class, args);
  }
}
