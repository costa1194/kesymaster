package br.com.costa.miguel.keymaster;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties  // ativa o scan do @ConfigurationProperties (KeycloakProperties)
public class KeymasterApplication {

    static void main(String[] args) {
        SpringApplication.run(KeymasterApplication.class, args);
    }

}
