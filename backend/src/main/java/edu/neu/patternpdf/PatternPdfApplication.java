package edu.neu.patternpdf;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Spring Boot entry point for the PatternPDF backend. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PatternPdfApplication {

    public static void main(String[] args) {
        SpringApplication.run(PatternPdfApplication.class, args);
    }
}
