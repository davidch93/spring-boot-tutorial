package com.dch.tutorial.thymeleaf.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Protects the forms against cross-site request forgery: every POST needs the token that the pages put in their forms,
 * so a form on another website cannot add, change or remove cities and weather. There is no login, everyone may open
 * every page.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // CSRF protection is on by default, only the login that Spring Security adds otherwise is left out.
        http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
        return http.build();
    }
}
