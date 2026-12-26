package com.airbnb.hotel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication(scanBasePackages = {"com.airbnb.hotel", "com.airbnb.shared"})
public class HotelServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(HotelServiceApplication.class, args);
  }
}
