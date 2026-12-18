package com.dch.tutorial.camunda.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Stops the application from starting when the REST credentials are missing or blank. Without this, Spring Boot
 * would keep an unresolved {@code ${REST_USERNAME}} as the user name, or generate a random password.
 *
 * @author David.Christianto
 */
@Component
public class RestCredentialsValidator {

    /**
     * Fails with {@link IllegalStateException} if the user name or password is blank. A variable that is not set at
     * all already fails earlier, because the {@code @Value} placeholder cannot be resolved.
     */
    public RestCredentialsValidator(@Value("${REST_USERNAME}") String username,
                                    @Value("${REST_PASSWORD}") String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new IllegalStateException("REST_USERNAME and REST_PASSWORD must be set and not blank");
        }
    }
}
