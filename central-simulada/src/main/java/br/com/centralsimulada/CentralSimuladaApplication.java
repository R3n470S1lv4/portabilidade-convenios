package br.com.centralsimulada;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CentralSimuladaApplication {

    public static void main(String[] args) {
        SpringApplication.run(CentralSimuladaApplication.class, args);
    }
}
