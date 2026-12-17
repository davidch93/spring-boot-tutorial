package com.dch.tutorial.thymeleaf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the open weather map API.
 *
 * @param api   URL of the current weather endpoint.
 * @param appId API key, read from the environment variable {@code OPENWEATHERMAP_APP_ID}. Blank when not set.
 * @author David.Christianto
 */
@ConfigurationProperties(prefix = "openweathermap")
public record OpenWeatherMapSetting(String api, String appId) {

    /**
     * @return true when an API key is configured.
     */
    public boolean hasAppId() {
        return appId != null && !appId.isBlank();
    }
}
