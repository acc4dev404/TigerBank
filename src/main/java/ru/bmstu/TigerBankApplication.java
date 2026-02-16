package ru.bmstu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class TigerBankApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(TigerBankApplication.class, args);
    }
}