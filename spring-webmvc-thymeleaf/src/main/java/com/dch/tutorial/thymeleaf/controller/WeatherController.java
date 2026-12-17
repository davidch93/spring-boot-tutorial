package com.dch.tutorial.thymeleaf.controller;

import com.dch.tutorial.thymeleaf.common.pagination.PageWrapper;
import com.dch.tutorial.thymeleaf.common.validator.UpdateValidationGroup;
import com.dch.tutorial.thymeleaf.dto.CityDto;
import com.dch.tutorial.thymeleaf.dto.OpenWeatherMapDto;
import com.dch.tutorial.thymeleaf.entity.WeatherEntity;
import com.dch.tutorial.thymeleaf.enums.DataStatus;
import com.dch.tutorial.thymeleaf.service.CityService;
import com.dch.tutorial.thymeleaf.service.OpenWeatherMapClient;
import com.dch.tutorial.thymeleaf.service.WeatherLookupException;
import com.dch.tutorial.thymeleaf.service.WeatherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

import java.util.Locale;

/**
 * Controller that manage weather view.
 *
 * @author David.Christianto
 */
@Controller
@RequestMapping(value = "/weather")
public class WeatherController {

    @Autowired
    private MessageSource messageSource;

    @Autowired
    private CityService cityService;

    @Autowired
    private WeatherService weatherService;

    @Autowired
    private OpenWeatherMapClient openWeatherMapClient;

    @GetMapping(value = "/create")
    public ModelAndView createPage(ModelAndView mav, CityDto cityDto) {
        mav.addObject("cities", cityService.getAll());
        mav.addObject("activeTab", "weather");
        mav.setViewName("weather/weather-form");
        return mav;
    }

    @PostMapping(value = "/search-by-city")
    public ModelAndView searchByCity(ModelAndView mav, @Validated(UpdateValidationGroup.class) CityDto cityDto,
                                     BindingResult bindingResult, Locale locale) {
        mav.addObject("cities", cityService.getAll());
        mav.setViewName("weather/weather-form");
        if (!bindingResult.hasErrors()) {
            try {
                mav.addObject("openWeatherMap", openWeatherMapClient.lookup(cityDto.getName()));
                mav.addObject("cityDto", cityDto);
            } catch (WeatherLookupException ex) {
                mav.addObject("error", messageSource.getMessage(ex.getMessageKey(),
                        new String[]{cityDto.getName()}, locale));
            }
        }

        mav.addObject("activeTab", "weather");
        return mav;
    }

    @PostMapping(value = "/create")
    public ModelAndView createWeather(ModelAndView mav, @Validated(UpdateValidationGroup.class) CityDto cityDto,
                                      BindingResult bindingResult, Locale locale) {
        if (!bindingResult.hasErrors()) {
            OpenWeatherMapDto openWeatherMapDto;
            try {
                openWeatherMapDto = openWeatherMapClient.lookup(cityDto.getName());
            } catch (WeatherLookupException ex) {
                mav.addObject("cities", cityService.getAll());
                mav.addObject("error", messageSource.getMessage(ex.getMessageKey(),
                        new String[]{cityDto.getName()}, locale));
                mav.setViewName("weather/weather-form");
                mav.addObject("activeTab", "weather");
                return mav;
            }

            for (OpenWeatherMapDto.Weather weather : openWeatherMapDto.getWeather()) {
                WeatherEntity weatherEntity = new WeatherEntity();
                weatherEntity.setCityName(openWeatherMapDto.getName());
                weatherEntity.setCountry(openWeatherMapDto.getSys().getCountry());
                weatherEntity.setIcon(weather.getIcon());
                weatherEntity.setDescription(weather.getDescription());
                weatherEntity.setTemp(openWeatherMapDto.getMain().getTemp());
                weatherEntity.setTempMin(openWeatherMapDto.getMain().getTemp_min());
                weatherEntity.setTempMax(openWeatherMapDto.getMain().getTemp_max());
                weatherEntity.setWindSpeed(openWeatherMapDto.getWind().getSpeed());
                weatherEntity.setCloud(openWeatherMapDto.getClouds().getAll());
                weatherEntity.setPressure(openWeatherMapDto.getMain().getPressure());
                weatherEntity.setLat(openWeatherMapDto.getCoord().getLat());
                weatherEntity.setLon(openWeatherMapDto.getCoord().getLon());
                weatherService.save(weatherEntity);
            }

            mav.addObject("message", messageSource.getMessage("msg.success.weather.created",
                    new String[]{cityDto.getName()}, locale));
            mav.setViewName("weather/weather");
        } else {
            mav.addObject("cities", cityService.getAll());
            mav.setViewName("weather/weather-form");
        }

        mav.addObject("activeTab", "weather");
        return mav;
    }

    @PostMapping(value = "/search")
    public ModelAndView searchWeathers(ModelAndView mav, Pageable pageable, CityDto cityDto) {
        PageWrapper<WeatherEntity> page = new PageWrapper<>(weatherService.getByCityName(pageable, cityDto.getName()),
                "/weather/get-all");
        mav.addObject("page", page);
        mav.addObject("cityName", cityDto.getName());
        mav.addObject("activeTab", "weather");
        mav.setViewName("weather/weather");
        return mav;
    }

    @GetMapping(value = "/get-all")
    public ModelAndView getAll(ModelAndView mav, Pageable pageable, @RequestParam("cityName") String cityName) {
        PageWrapper<WeatherEntity> page = new PageWrapper<>(weatherService.getByCityName(pageable, cityName),
                "/weather/get-all");
        mav.addObject("page", page);
        mav.addObject("cityName", cityName);
        mav.addObject("activeTab", "weather");
        mav.setViewName("weather/weather");
        return mav;
    }

    @PostMapping(value = "/remove/{id}")
    public ModelAndView removeWeather(ModelAndView mav, @PathVariable("id") Long weatherId, Locale locale) {
        WeatherEntity weatherEntity = weatherService.get(weatherId)
                .filter(weather -> weather.getStatus() == DataStatus.ACTIVATED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Weather with ID " + weatherId + " not found!"));
        weatherService.remove(weatherEntity);

        mav.addObject("message", messageSource.getMessage("msg.success.weather.removed",
                new String[]{weatherEntity.getCityName()}, locale));
        mav.setViewName("weather/weather");
        mav.addObject("activeTab", "weather");
        return mav;
    }
}
