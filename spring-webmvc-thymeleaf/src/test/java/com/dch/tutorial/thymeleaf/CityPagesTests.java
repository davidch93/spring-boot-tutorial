package com.dch.tutorial.thymeleaf;

import com.dch.tutorial.thymeleaf.entity.CityEntity;
import com.dch.tutorial.thymeleaf.enums.DataStatus;
import com.dch.tutorial.thymeleaf.repository.CityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Every page and form of the city module, through the web layer on H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CityPagesTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CityRepository cities;

    @BeforeEach
    void emptyDatabase() {
        cities.deleteAll();
    }

    @Test
    void homePageAndCityPageRenderWithTheirStylesAndScripts() throws Exception {
        for (String url : List.of("/", "/city")) {
            String html = mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("text/html"))
                    .andReturn().getResponse().getContentAsString();
            assertThat(html).contains("City Controller".isEmpty() ? "" : "list-group-item active");
            // Every local stylesheet and script of the page can be fetched.
            Matcher matcher = Pattern.compile("(?:href|src)=\"(/(?:webjars|css|js)/[^\"]+)\"").matcher(html);
            List<String> assets = new ArrayList<>();
            while (matcher.find())
                assets.add(matcher.group(1));
            assertThat(assets).hasSize(6);
            for (String asset : assets)
                mvc.perform(get(asset)).andExpect(status().isOk());
        }
    }

    @Test
    void createPageShowsTheForm() throws Exception {
        mvc.perform(get("/city/create")).andExpect(status().isOk()).andExpect(view().name("city/city-form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("action=\"/city/create\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"name\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"countryCode\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Create City")));
    }

    @Test
    void createStoresTheCityAndSaysSo() throws Exception {
        mvc.perform(post("/city/create").param("name", "Bandung").param("countryCode", "id"))
                .andExpect(status().isOk()).andExpect(view().name("city/city"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("City with name Bandung successfully created.")));

        List<CityEntity> stored = cities.findAll();
        assertThat(stored).singleElement().satisfies(city -> {
            assertThat(city.getName()).isEqualTo("Bandung");
            assertThat(city.getCountryCode()).isEqualTo("id");
            assertThat(city.getStatus()).isEqualTo(DataStatus.ACTIVATED);
            assertThat(city.getCreatedDate()).isNotNull();
        });
    }

    @Test
    void createWithoutNameOrCountryShowsTheFormAgain() throws Exception {
        mvc.perform(post("/city/create").param("name", " ").param("countryCode", ""))
                .andExpect(status().isOk()).andExpect(view().name("city/city-form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"required\"")));
        assertThat(cities.count()).isZero();
    }

    @Test
    void editPageShowsTheCityAndEditKeepsItsCreationDate() throws Exception {
        CityEntity city = save("Bandung", "id");
        var createdDate = cities.findById(city.getCityId()).orElseThrow().getCreatedDate();
        assertThat(createdDate).isNotNull();

        mvc.perform(get("/city/edit/" + city.getCityId())).andExpect(status().isOk())
                .andExpect(view().name("city/city-form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"Bandung\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("action=\"/city/edit/" + city.getCityId() + "\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Edit City")));

        mvc.perform(post("/city/edit/" + city.getCityId()).param("name", "Singapore").param("countryCode", "sg"))
                .andExpect(status().isOk()).andExpect(view().name("city/city"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("City with name Singapore successfully edited.")));

        assertThat(cities.count()).isEqualTo(1);
        CityEntity edited = cities.findById(city.getCityId()).orElseThrow();
        assertThat(edited.getName()).isEqualTo("Singapore");
        assertThat(edited.getCountryCode()).isEqualTo("sg");
        assertThat(edited.getStatus()).isEqualTo(DataStatus.ACTIVATED);
        assertThat(edited.getCreatedDate()).isEqualTo(createdDate);
        assertThat(edited.getModifiedDate()).isNotNull();
    }

    @Test
    void editWithoutNameShowsTheFormAgainAndChangesNothing() throws Exception {
        CityEntity city = save("Bandung", "id");
        mvc.perform(post("/city/edit/" + city.getCityId()).param("name", "").param("countryCode", "sg"))
                .andExpect(status().isOk()).andExpect(view().name("city/city-form"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("action=\"/city/edit/" + city.getCityId() + "\"")));
        assertThat(cities.findById(city.getCityId()).orElseThrow().getName()).isEqualTo("Bandung");
    }

    @Test
    void anUnknownCityIsNotFound() throws Exception {
        mvc.perform(get("/city/edit/999")).andExpect(status().isNotFound());
        mvc.perform(post("/city/edit/999").param("name", "x").param("countryCode", "id")).andExpect(status().isNotFound());
        mvc.perform(post("/city/remove/999")).andExpect(status().isNotFound());
    }

    @Test
    void searchFindsCitiesByPartOfTheNameWithoutCase() throws Exception {
        save("Bandung", "id");
        save("Jakarta", "id");
        save("Singapore", "sg");

        String html = mvc.perform(post("/city/search").param("name", "NG")).andExpect(status().isOk())
                .andExpect(view().name("city/city")).andReturn().getResponse().getContentAsString();
        assertThat(rows(html)).hasSize(2);
        assertThat(html).contains("Bandung", "Singapore").doesNotContain("Jakarta");
        assertThat(html).contains("<td>id</td>", "<td>sg</td>");

        assertThat(rows(mvc.perform(post("/city/search").param("name", "")).andReturn().getResponse().getContentAsString()))
                .hasSize(3);
        assertThat(rows(mvc.perform(post("/city/search").param("name", "zzz")).andReturn().getResponse().getContentAsString()))
                .isEmpty();
    }

    @Test
    void theCityPageShowsNoListUntilSearched() throws Exception {
        save("Bandung", "id");
        assertThat(mvc.perform(get("/city")).andReturn().getResponse().getContentAsString()).doesNotContain("Bandung");
    }

    @Test
    void pagesOfFiveCities() throws Exception {
        for (int i = 1; i <= 12; i++)
            save("City %02d".formatted(i), "id");

        String first = mvc.perform(post("/city/search").param("name", "City")).andReturn().getResponse().getContentAsString();
        assertThat(rows(first)).hasSize(5);
        assertThat(first).contains("City 01", "City 05").doesNotContain("City 06");
        // 12 cities make 3 pages, linked from the pagination bar, and a page link keeps the search.
        assertThat(first).contains("/city/get-all?page=1&amp;size=5&amp;name=City");
        assertThat(first).contains("/city/get-all?page=2&amp;size=5&amp;name=City");
        assertThat(first).doesNotContain("page=3");

        String second = mvc.perform(get("/city/get-all").param("name", "City").param("page", "1").param("size", "5"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(rows(second)).hasSize(5);
        assertThat(second).contains("City 06", "City 10").doesNotContain("City 05", "City 11");

        String third = mvc.perform(get("/city/get-all").param("name", "City").param("page", "2"))
                .andReturn().getResponse().getContentAsString();
        assertThat(rows(third)).hasSize(2);
        assertThat(third).contains("City 11", "City 12");

        // Without a size the page still has five.
        assertThat(rows(mvc.perform(get("/city/get-all").param("name", "City")).andReturn().getResponse().getContentAsString()))
                .hasSize(5);
    }

    @Test
    void removeOnlyMarksTheCityAsDeleted() throws Exception {
        CityEntity city = save("Bandung", "id");
        save("Jakarta", "id");

        mvc.perform(post("/city/remove/" + city.getCityId())).andExpect(status().isOk()).andExpect(view().name("city/city"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("City with name Bandung successfully removed.")));

        assertThat(cities.findById(city.getCityId())).get().extracting(CityEntity::getStatus).isEqualTo(DataStatus.DELETED);
        assertThat(cities.count()).isEqualTo(2);

        String html = mvc.perform(post("/city/search").param("name", "")).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Jakarta").doesNotContain("Bandung");
        mvc.perform(get("/city/edit/" + city.getCityId())).andExpect(status().isNotFound());
    }

    @Test
    void theListOffersEditAndRemoveForEveryCity() throws Exception {
        CityEntity city = save("Bandung", "id");
        String html = mvc.perform(post("/city/search").param("name", "")).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("href=\"/city/edit/" + city.getCityId() + "\"")
                .contains("action=\"/city/remove/" + city.getCityId() + "\"")
                .contains("Are you sure want to remove City with name Bandung?");
    }

    private CityEntity save(String name, String countryCode) {
        CityEntity city = new CityEntity();
        city.setName(name);
        city.setCountryCode(countryCode);
        city.setStatus(DataStatus.ACTIVATED);
        return cities.save(city);
    }

    /** The edit links, one for every city in the list. */
    static List<String> rows(String html) {
        Matcher matcher = Pattern.compile("href=\"/city/edit/(\\d+)\"").matcher(html);
        List<String> ids = new ArrayList<>();
        while (matcher.find())
            ids.add(matcher.group(1));
        return ids;
    }
}
