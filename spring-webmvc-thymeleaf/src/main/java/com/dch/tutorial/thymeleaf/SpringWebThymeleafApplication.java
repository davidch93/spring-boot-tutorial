package com.dch.tutorial.thymeleaf;

import com.dch.tutorial.thymeleaf.config.OpenWeatherMapSetting;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Main application of Spring Web MVC using Thymeleaf and used to start
 * application.
 *
 * @author David.Christianto
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableConfigurationProperties(OpenWeatherMapSetting.class)
public class SpringWebThymeleafApplication {

    /**
     * Main method to start application.
     *
     * @param args arguments.
     */
    public static void main(String... args) {
        SpringApplication.run(SpringWebThymeleafApplication.class, args);
    }
}
