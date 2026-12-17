package com.dch.tutorial.thymeleaf.service;

import com.dch.tutorial.thymeleaf.config.OpenWeatherMapSetting;
import com.dch.tutorial.thymeleaf.dto.OpenWeatherMapDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Client of the open weather map current weather API.
 *
 * @author David.Christianto
 */
@Component
public class OpenWeatherMapClient {

    private final OpenWeatherMapSetting setting;
    private final RestClient restClient;

    public OpenWeatherMapClient(OpenWeatherMapSetting setting, RestClient.Builder restClientBuilder) {
        this.setting = setting;
        this.restClient = restClientBuilder.build();
    }

    /**
     * Fetch the current weather of a city.
     *
     * @param city name of the city, optionally followed by a comma and the country code.
     * @return the weather.
     * @throws WeatherLookupException if the API key is not configured or the API does not answer with a weather.
     */
    public OpenWeatherMapDto lookup(String city) {
        if (!setting.hasAppId())
            throw new WeatherLookupException("msg.error.weather.appid.missing", null);

        try {
            OpenWeatherMapDto weather = restClient.get()
                    .uri(setting.api() + "?q={q}&appid={appid}", city, setting.appId())
                    .retrieve()
                    .body(OpenWeatherMapDto.class);
            if (weather == null || weather.getWeather() == null || weather.getMain() == null
                    || weather.getSys() == null || weather.getWind() == null || weather.getClouds() == null
                    || weather.getCoord() == null)
                throw new WeatherLookupException("msg.error.weather.unavailable", null);
            return weather;
        } catch (RestClientException ex) {
            // The message of the exception holds the request URL, and with it the key. Do not pass it on.
            throw new WeatherLookupException("msg.error.weather.unavailable", null);
        }
    }
}
