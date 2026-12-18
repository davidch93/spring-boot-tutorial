package com.dch.tutorial.thymeleaf;

import com.dch.tutorial.thymeleaf.entity.CityEntity;
import com.dch.tutorial.thymeleaf.repository.CityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

    @BeforeEach
    void emptyDatabase() {
        cities.deleteAll();
    }

    @Test
    void postsWithoutTheTokenAreRefusedAndChangeNothing() throws Exception {
        CityEntity city = new CityEntity();
        city.setName("Bandung");
        city.setCountryCode("id");
        city = cities.save(city);

        mvc.perform(post("/city/create").param("name", "Evil").param("countryCode", "xx"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/city/edit/" + city.getCityId()).param("name", "Evil").param("countryCode", "xx"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/city/remove/" + city.getCityId())).andExpect(status().isForbidden());
        mvc.perform(post("/weather/create").param("name", "Bandung,id")).andExpect(status().isForbidden());
        mvc.perform(post("/weather/remove/1")).andExpect(status().isForbidden());

        assertThat(cities.findAll()).singleElement()
                .satisfies(stored -> assertThat(stored.getName()).isEqualTo("Bandung"));
    }

    @Test
    void postsWithTheTokenWork() throws Exception {
        mvc.perform(post("/city/create").param("name", "Bandung").param("countryCode", "id").with(csrf()))
                .andExpect(status().isOk());
        assertThat(cities.count()).isEqualTo(1);
    }

    @Test
    void theFormsCarryTheToken() throws Exception {
        mvc.perform(get("/city/create")).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        mvc.perform(get("/weather/create")).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }
}
