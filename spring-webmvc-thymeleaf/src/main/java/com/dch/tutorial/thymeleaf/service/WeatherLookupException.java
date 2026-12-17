package com.dch.tutorial.thymeleaf.service;

/**
 * Thrown when the current weather of a city cannot be fetched from open weather map.
 *
 * @author David.Christianto
 */
public class WeatherLookupException extends RuntimeException {

    private final String messageKey;

    public WeatherLookupException(String messageKey, Throwable cause) {
        super(messageKey, cause);
        this.messageKey = messageKey;
    }

    /**
     * @return the key in the message bundle that tells the user what went wrong.
     */
    public String getMessageKey() {
        return messageKey;
    }
}
