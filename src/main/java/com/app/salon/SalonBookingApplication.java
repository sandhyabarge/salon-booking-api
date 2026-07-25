package com.app.salon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @sbarge This is Salon Booking Application
 */
@SpringBootApplication
@EnableScheduling
public class SalonBookingApplication {
    public static void main(String[] args) {
        SpringApplication.run(SalonBookingApplication.class, args);
    }
}
