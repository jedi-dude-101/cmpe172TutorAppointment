package com.zander.appointments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

@SpringBootApplication// (exclude = {SecurityAutoConfiguration.class})
public class Cmpe172TutorAppointmentApplication {

    public static void main(String[] args) {
        SpringApplication.run(Cmpe172TutorAppointmentApplication.class, args);
    }

}
