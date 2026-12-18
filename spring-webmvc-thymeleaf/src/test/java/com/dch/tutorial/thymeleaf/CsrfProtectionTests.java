package com.dch.tutorial.thymeleaf;

import com.dch.tutorial.thymeleaf.entity.CityEntity;
import com.dch.tutorial.thymeleaf.entity.WeatherEntity;
import com.dch.tutorial.thymeleaf.enums.DataStatus;
import com.dch.tutorial.thymeleaf.repository.CityRepository;
import com.dch.tutorial.thymeleaf.repository.WeatherRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A form sent from another website has no CSRF token, so nothing may change.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CsrfProtectionTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CityRepository cities;

    @Autowired
    private WeatherRepository weathers;

    @BeforeEach
    void emptyDatabase() {
        cities.deleteAll();
        weathers.deleteAll();
    }

    // The database is shared with the other test classes, so leave nothing in it.
    @AfterEach
    void leaveNothingBehind() {
        weathers.deleteAll();
        cities.deleteAll();
    }

    @Test
    void postsWithoutTheTokenAreRefusedAndChangeNothing() throws Exception {
        CityEntity city = saveCity();
        WeatherEntity weather = saveWeather();

        mvc.perform(post("/city/create").param("name", "Evil").param("countryCode", "xx"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/city/edit/" + city.getCityId()).param("name", "Evil").param("countryCode", "xx"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/city/remove/" + city.getCityId())).andExpect(status().isForbidden());
        mvc.perform(post("/weather/create").param("name", "Bandung,id")).andExpect(status().isForbidden());
        mvc.perform(post("/weather/remove/" + weather.getWeatherId())).andExpect(status().isForbidden());

        assertThat(cities.findAll()).singleElement().satisfies(stored -> {
            assertThat(stored.getName()).isEqualTo("Bandung");
            assertThat(stored.getStatus()).isEqualTo(DataStatus.ACTIVATED);
        });
        assertThat(weathers.findAll()).singleElement()
                .satisfies(stored -> assertThat(stored.getStatus()).isEqualTo(DataStatus.ACTIVATED));
    }

    @Test
    void everyFormOfEveryPageCarriesTheToken() throws Exception {
        CityEntity city = saveCity();
        saveWeather();

        // The search results show the remove forms of the rows.
        assertFormsHaveTheToken(mvc.perform(get("/city/create")).andReturn().getResponse().getContentAsString());
        assertFormsHaveTheToken(
                mvc.perform(get("/city/edit/" + city.getCityId())).andReturn().getResponse().getContentAsString());
        assertFormsHaveTheToken(mvc.perform(get("/weather/create")).andReturn().getResponse().getContentAsString());
        assertFormsHaveTheToken(searchResults("/city/search"));
        assertFormsHaveTheToken(searchResults("/weather/search"));
    }

    private String searchResults(String url) throws Exception {
        // Searching is itself a POST, so it needs the token as well.
        return mvc.perform(Posts.post(url).param("name", "")).andReturn().getResponse().getContentAsString();
    }

    private void assertFormsHaveTheToken(String html) {
        Matcher forms = Pattern.compile("<form\\b").matcher(html);
        int formCount = 0;
        while (forms.find())
            formCount++;
        Matcher tokens = Pattern.compile("<input[^>]*name=\"_csrf\"").matcher(html);
        int tokenCount = 0;
        while (tokens.find())
            tokenCount++;
        assertThat(formCount).isPositive();
        assertThat(tokenCount).isEqualTo(formCount);
    }

    private CityEntity saveCity() {
        CityEntity city = new CityEntity();
        city.setName("Bandung");
        city.setCountryCode("id");
        city.setStatus(DataStatus.ACTIVATED);
        return cities.save(city);
    }

    private WeatherEntity saveWeather() {
        WeatherEntity weather = new WeatherEntity();
        weather.setCityName("Bandung");
        weather.setCountry("ID");
        weather.setIcon("10d");
        weather.setDescription("light rain");
        weather.setTemp(300.15);
        weather.setTempMin(298.15);
        weather.setTempMax(302.15);
        weather.setWindSpeed(3.6);
        weather.setCloud(75);
        weather.setPressure(1010);
        weather.setLat(-6.9);
        weather.setLon(107.6);
        weather.setStatus(DataStatus.ACTIVATED);
        return weathers.save(weather);
    }
}
