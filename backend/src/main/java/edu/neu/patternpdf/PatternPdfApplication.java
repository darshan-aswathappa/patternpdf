package edu.neu.patternpdf;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Spring Boot entry point for the PatternPDF backend. */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class PatternPdfApplication {

    public static void main(String[] args) {
        SpringApplication.run(PatternPdfApplication.class, args);
    }
}
