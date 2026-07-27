package com.meudindin.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class MeuDinDinApplication {

    public static void main(String[] args) {
        SpringApplication.run(MeuDinDinApplication.class, args);
    }
}
