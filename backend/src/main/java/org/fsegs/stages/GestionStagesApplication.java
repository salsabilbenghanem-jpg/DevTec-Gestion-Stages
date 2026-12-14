package org.fsegs.stages;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GestionStagesApplication {
    public static void main(String[] args) {
        SpringApplication.run(GestionStagesApplication.class, args);
    }
}
