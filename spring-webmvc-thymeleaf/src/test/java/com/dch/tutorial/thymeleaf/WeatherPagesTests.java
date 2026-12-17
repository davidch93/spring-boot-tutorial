package com.dch.tutorial.thymeleaf;

import com.dch.tutorial.thymeleaf.entity.CityEntity;
import com.dch.tutorial.thymeleaf.entity.WeatherEntity;
import com.dch.tutorial.thymeleaf.enums.DataStatus;
import com.dch.tutorial.thymeleaf.repository.CityRepository;
import com.dch.tutorial.thymeleaf.repository.WeatherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Every page and form of the weather module, through the web layer on H2, with OpenWeatherMap stubbed.
 */
@SpringBootTest(properties = "openweathermap.app-id=test-key")
@AutoConfigureMockMvc
class WeatherPagesTests {

    private static final OpenWeatherMapStub STUB = OpenWeatherMapStub.get();

    @DynamicPropertySource
    static void openWeatherMap(DynamicPropertyRegistry registry) {
        registry.add("openweathermap.api", STUB::url);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CityRepository cities;

    @Autowired
    private WeatherRepository weathers;

    @BeforeEach
    void emptyDatabase() {
        weathers.deleteAll();
        cities.deleteAll();
        STUB.queries().clear();
    }

    @Test
    void weatherPageRenders() throws Exception {
        mvc.perform(get("/weather")).andExpect(status().isOk()).andExpect(view().name("weather/weather"))
                .andExpect(content().string(containsString("action=\"/weather/search\"")))
                .andExpect(content().string(containsString("href=\"/weather/create\"")));
    }

    @Test
    void createPageListsTheCities() throws Exception {
        saveCity("Bandung", "id");
        saveCity("Singapore", "sg");
        mvc.perform(get("/weather/create")).andExpect(status().isOk()).andExpect(view().name("weather/weather-form"))
                .andExpect(content().string(containsString("value=\"Bandung,id\"")))
                .andExpect(content().string(containsString("value=\"Singapore,sg\"")))
                .andExpect(content().string(containsString("action=\"/weather/search-by-city\"")));
    }

    @Test
    void searchByCityShowsTheWeatherOfOpenWeatherMap() throws Exception {
        saveCity("Bandung", "id");
        mvc.perform(post("/weather/search-by-city").param("name", "Bandung,id")).andExpect(status().isOk())
                .andExpect(view().name("weather/weather-form"))
                .andExpect(content().string(containsString("Bandung, ID")))
                .andExpect(content().string(containsString("light rain")))
                .andExpect(content().string(containsString("img/w/10d.png")))
                .andExpect(content().string(containsString("images/flags/id.png")))
                .andExpect(content().string(containsString("27.00°C temperature from 25.00°C to 29.00°C, wind 3.60 m/s. clouds 75%, 1010 hpa")
                ));
        assertThat(STUB.queries()).containsExactly("q=Bandung,id&appid=test-key");
        // Nothing is stored by a search.
        assertThat(weathers.count()).isZero();
    }

    @Test
    void searchByCityWithoutNameShowsTheFormAgain() throws Exception {
        mvc.perform(post("/weather/search-by-city").param("name", "")).andExpect(status().isOk())
                .andExpect(view().name("weather/weather-form"));
        assertThat(STUB.queries()).isEmpty();
    }

    @Test
    void createStoresOneEntryForEveryWeatherOfTheAnswer() throws Exception {
        mvc.perform(post("/weather/create").param("name", "Bandung,id")).andExpect(status().isOk())
                .andExpect(view().name("weather/weather"))
                .andExpect(content().string(containsString("Weather with city Bandung,id successfully created.")));

        assertThat(weathers.findAll()).singleElement().satisfies(weather -> {
            assertThat(weather.getCityName()).isEqualTo("Bandung");
            assertThat(weather.getCountry()).isEqualTo("ID");
            assertThat(weather.getIcon()).isEqualTo("10d");
            assertThat(weather.getDescription()).isEqualTo("light rain");
            assertThat(weather.getTemp()).isEqualTo(300.15);
            assertThat(weather.getTempMin()).isEqualTo(298.15);
            assertThat(weather.getTempMax()).isEqualTo(302.15);
            assertThat(weather.getWindSpeed()).isEqualTo(3.6);
            assertThat(weather.getCloud()).isEqualTo(75);
            assertThat(weather.getPressure()).isEqualTo(1010);
            assertThat(weather.getLat()).isEqualTo(-6.9039);
            assertThat(weather.getLon()).isEqualTo(107.6186);
            assertThat(weather.getStatus()).isEqualTo(DataStatus.ACTIVATED);
            assertThat(weather.getCreatedDate()).isNotNull();
        });
    }

    @Test
    void createWithoutACityShowsTheFormWithTheHint() throws Exception {
        saveCity("Bandung", "id");
        mvc.perform(post("/weather/create").param("name", "")).andExpect(status().isOk())
                .andExpect(view().name("weather/weather-form"))
                .andExpect(content().string(containsString("Please select City and search Weather first before create!")));
        assertThat(weathers.count()).isZero();
    }

    @Test
    void aCityThatOpenWeatherMapDoesNotKnowIsReportedOnTheForm() throws Exception {
        for (String url : List.of("/weather/search-by-city", "/weather/create"))
            mvc.perform(post(url).param("name", "Nowhere")).andExpect(status().isOk())
                    .andExpect(view().name("weather/weather-form"))
                    .andExpect(content().string(containsString("The weather of Nowhere could not be fetched from OpenWeatherMap.")))
                    // and the key does not leak into the page
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("test-key"))));
        assertThat(weathers.count()).isZero();
    }

    @Test
    void searchFindsWeatherByPartOfTheCityNameWithoutCase() throws Exception {
        saveWeather("Bandung");
        saveWeather("Jakarta");

        String html = mvc.perform(post("/weather/search").param("name", "BAND")).andExpect(status().isOk())
                .andExpect(view().name("weather/weather")).andReturn().getResponse().getContentAsString();
        assertThat(removeForms(html)).hasSize(1);
        assertThat(html).contains("Bandung, ID", "light rain", "Geo coords", "[-6.90, 107.62]").doesNotContain("Jakarta");
        assertThat(removeForms(mvc.perform(post("/weather/search").param("name", "")).andReturn().getResponse()
                .getContentAsString())).hasSize(2);
    }

    @Test
    void pagesOfFiveWeathers() throws Exception {
        for (int i = 1; i <= 12; i++)
            saveWeather("City %02d".formatted(i));

        String first = mvc.perform(post("/weather/search").param("name", "City")).andReturn().getResponse().getContentAsString();
        assertThat(removeForms(first)).hasSize(5);
        assertThat(first).contains("City 01", "City 05").doesNotContain("City 06");
        assertThat(first).contains("/weather/get-all?page=1&amp;size=5&amp;cityName=City");

        // The links of the pagination bar lead to the other pages.
        String second = mvc.perform(get("/weather/get-all").param("page", "1").param("size", "5").param("cityName", "City"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(removeForms(second)).hasSize(5);
        assertThat(second).contains("City 06", "City 10").doesNotContain("City 05", "City 11");

        String third = mvc.perform(get("/weather/get-all").param("page", "2").param("cityName", "City"))
                .andReturn().getResponse().getContentAsString();
        assertThat(removeForms(third)).hasSize(2);
        assertThat(third).contains("City 11", "City 12");
    }

    @Test
    void removeOnlyMarksTheWeatherAsDeleted() throws Exception {
        WeatherEntity bandung = saveWeather("Bandung");
        saveWeather("Jakarta");

        mvc.perform(post("/weather/remove/" + bandung.getWeatherId())).andExpect(status().isOk())
                .andExpect(view().name("weather/weather"))
                .andExpect(content().string(containsString("Weather with city Bandung successfully removed.")));

        assertThat(weathers.findById(bandung.getWeatherId())).get().extracting(WeatherEntity::getStatus)
                .isEqualTo(DataStatus.DELETED);
        assertThat(weathers.count()).isEqualTo(2);

        String html = mvc.perform(post("/weather/search").param("name", "")).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Jakarta").doesNotContain("Bandung");
        mvc.perform(post("/weather/remove/" + bandung.getWeatherId())).andExpect(status().isNotFound());
        mvc.perform(post("/weather/remove/999")).andExpect(status().isNotFound());
    }

    private CityEntity saveCity(String name, String countryCode) {
        CityEntity city = new CityEntity();
        city.setName(name);
        city.setCountryCode(countryCode);
        city.setStatus(DataStatus.ACTIVATED);
        return cities.save(city);
    }

    private WeatherEntity saveWeather(String cityName) {
        WeatherEntity weather = new WeatherEntity();
        weather.setCityName(cityName);
        weather.setCountry("ID");
        weather.setIcon("10d");
        weather.setDescription("light rain");
        weather.setTemp(300.15);
        weather.setTempMin(298.15);
        weather.setTempMax(302.15);
        weather.setWindSpeed(3.6);
        weather.setCloud(75);
        weather.setPressure(1010);
        weather.setLat(-6.9039);
        weather.setLon(107.6186);
        weather.setStatus(DataStatus.ACTIVATED);
        return weathers.save(weather);
    }

    /** The remove forms, one for every weather in the list. */
    private static List<String> removeForms(String html) {
        Matcher matcher = Pattern.compile("action=\"/weather/remove/(\\d+)\"").matcher(html);
        return matcher.results().map(result -> result.group(1)).toList();
    }
}
