package ca.vinaitsolution.vinafoodservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Point d'entrée de la plateforme VinaFoodService (monolithe modulaire, ADR 0001). */
@SpringBootApplication
@ConfigurationPropertiesScan
public class VinaFoodServiceApplication {

    public static void main(String[] arguments) {
        SpringApplication.run(VinaFoodServiceApplication.class, arguments);
    }
}
