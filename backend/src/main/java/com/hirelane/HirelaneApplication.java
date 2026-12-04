package com.hirelane;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class HirelaneApplication {

  public static void main(String[] args) {
    SpringApplication.run(HirelaneApplication.class, args);
  }
}
