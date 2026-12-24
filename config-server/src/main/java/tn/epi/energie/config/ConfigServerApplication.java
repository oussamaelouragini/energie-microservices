package tn.epi.energie.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Point d'entree du serveur de configuration centralisee.
 *
 * <p>Role : lit les fichiers de configuration stockes dans le depot local
 * {@code classpath:/config/} (profil {@code native}) et les expose via l'API
 * REST de Spring Cloud Config. Les autres microservices importent leur
 * configuration au demarrage avec {@code spring.config.import=configserver:http://localhost:8888}.</p>
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
