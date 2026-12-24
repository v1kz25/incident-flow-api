package dev.incidentflow.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.incidentflow.api.repository.IncidentRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas del feed incremental: reconexión, permisos y datos nuevos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class IncidentFeedApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @BeforeEach
    void cleanIncidents() {
        incidentRepository.deleteAll();
    }

    @Test
    @DisplayName("Tras reconectar con afterId no se repiten eventos y sí aparecen los nuevos")
    void shouldResumeFromAfterId_whenClientReconnects() throws Exception {
        String requester = login("nora@incidentflow.local", "requester123");
        String agent = login("alex@incidentflow.local", "agent123");
        long incidentId = createIncident(requester);

        MvcResult first = mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + requester)
                        .param("afterId", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("CREATED"))
                .andExpect(jsonPath("$[0].incidentId").value(incidentId))
                .andReturn();
        Number lastId = JsonPath.read(first.getResponse().getContentAsString(), "$[0].id");

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INVESTIGATING","version":0}
                                """))
                .andExpect(status().isOk());

        MvcResult resumed = mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + requester)
                        .param("afterId", String.valueOf(lastId.longValue())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("STATUS_CHANGED"))
                .andExpect(jsonPath("$[0].incidentVersion").value(1))
                .andReturn();

        List<Integer> ids = JsonPath.read(resumed.getResponse().getContentAsString(), "$[*].id");
        assertThat(ids).doesNotContain(lastId.intValue());
    }

    @Test
    @DisplayName("Un solicitante no recibe eventos de incidentes ajenos")
    void shouldHideForeignEvents_whenRequesterPollsFeed() throws Exception {
        String nora = login("nora@incidentflow.local", "requester123");
        String alex = login("alex@incidentflow.local", "agent123");
        createIncident(alex);

        mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + nora))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + alex))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Sin token el feed responde 401 y un límite inválido responde 400")
    void shouldRejectUnauthorizedOrInvalidFeedQuery() throws Exception {
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isUnauthorized());

        String token = login("nora@incidentflow.local", "requester123");
        mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + token)
                        .param("afterId", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("afterId no puede ser negativo"));

        mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + token)
                        .param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("limit debe estar entre 1 y 100"));
    }

    private long createIncident(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Caída del portal","description":"Error 500 al iniciar sesión","severity":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }
}
