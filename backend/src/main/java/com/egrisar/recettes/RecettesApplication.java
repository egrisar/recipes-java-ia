package com.egrisar.recettes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RecettesApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecettesApplication.class, args);
    }
}
