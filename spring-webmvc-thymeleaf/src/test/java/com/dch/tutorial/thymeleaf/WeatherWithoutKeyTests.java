package com.dch.tutorial.thymeleaf;

import com.dch.tutorial.thymeleaf.repository.WeatherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static com.dch.tutorial.thymeleaf.Posts.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Without the key (environment variable OPENWEATHERMAP_APP_ID) the application starts, its other pages work, and only
 * the weather lookup says that the key is missing.
 */
@SpringBootTest(properties = "openweathermap.app-id=")
@AutoConfigureMockMvc
class WeatherWithoutKeyTests {

    private static final OpenWeatherMapStub STUB = OpenWeatherMapStub.get();

    @DynamicPropertySource
    static void openWeatherMap(DynamicPropertyRegistry registry) {
        registry.add("openweathermap.api", STUB::url);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private WeatherRepository weathers;

    // The database is shared with the other test classes, whatever order they run in.
    @BeforeEach
    void emptyDatabase() {
        weathers.deleteAll();
    }

    @Test
    void otherPagesStillWork() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/city")).andExpect(status().isOk());
        mvc.perform(get("/weather")).andExpect(status().isOk());
        mvc.perform(get("/weather/create")).andExpect(status().isOk());
    }

    @Test
    void theLookupSaysThatTheKeyIsMissingAndDoesNotCallOpenWeatherMap() throws Exception {
        STUB.queries().clear();
        for (String url : new String[]{"/weather/search-by-city", "/weather/create"})
            mvc.perform(post(url).param("name", "Bandung,id")).andExpect(status().isOk())
                    .andExpect(view().name("weather/weather-form"))
                    .andExpect(content().string(containsString("OPENWEATHERMAP_APP_ID")));
        assertThat(STUB.queries()).isEmpty();
        assertThat(weathers.count()).isZero();
    }
}
