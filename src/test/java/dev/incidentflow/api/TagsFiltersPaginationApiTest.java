package dev.incidentflow.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.incidentflow.api.repository.IncidentRepository;
import dev.incidentflow.api.repository.TagRepository;
import dev.incidentflow.api.repository.TeamRepository;
import dev.incidentflow.api.repository.UserAccountRepository;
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
 * Pruebas de etiquetas, filtros combinados y paginación.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TagsFiltersPaginationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @BeforeEach
    void clean() {
        incidentRepository.deleteAll();
        tagRepository.deleteAll();
    }

    @Test
    @DisplayName("Los filtros combinados y la paginación conservan el mismo criterio")
    void shouldKeepCombinedFilters_whenNavigatingPages() throws Exception {
        String agent = login("alex@incidentflow.local", "agent123");
        long redId = createTag(agent, "red");
        long blueId = createTag(agent, "blue");
        long alexId = userAccountRepository.findByEmailIgnoreCase("alex@incidentflow.local").orElseThrow().getId();
        long soporteId = teamRepository.findByName("Soporte").orElseThrow().getId();

        long first = createIncident(agent, "Caída de pagos", "El checkout falla", "HIGH");
        long second = createIncident(agent, "Caída de pagos secundaria", "Timeout en pagos", "HIGH");
        long third = createIncident(agent, "Lentitud del portal", "La home tarda", "LOW");
        tagIncident(agent, first, redId, 0);
        tagIncident(agent, second, redId, 0);
        tagIncident(agent, third, blueId, 0);
        assign(agent, first, alexId, soporteId, 1);
        assign(agent, second, alexId, soporteId, 1);
        changeStatus(agent, first, "INVESTIGATING", 2);
        changeStatus(agent, second, "INVESTIGATING", 2);

        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + agent)
                        .param("status", "INVESTIGATING")
                        .param("severity", "HIGH")
                        .param("assigneeId", String.valueOf(alexId))
                        .param("teamId", String.valueOf(soporteId))
                        .param("tagId", String.valueOf(redId))
                        .param("q", "pagos")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].tags[0].name").value("red"));

        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + agent)
                        .param("status", "INVESTIGATING")
                        .param("severity", "HIGH")
                        .param("assigneeId", String.valueOf(alexId))
                        .param("teamId", String.valueOf(soporteId))
                        .param("tagId", String.valueOf(redId))
                        .param("q", "pagos")
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    @DisplayName("Sin coincidencias se devuelve una página vacía")
    void shouldReturnEmptyPage_whenNoIncidentMatches() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");
        createIncident(token, "Solo uno", "Detalle", "LOW");

        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .param("status", "RESOLVED")
                        .param("q", "inexistente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    @DisplayName("Los parámetros de página o filtro inválidos se rechazan")
    void shouldReturnBadRequest_whenQueryParamsAreInvalid() throws Exception {
        String token = login("alex@incidentflow.local", "agent123");

        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La página no puede ser negativa"));

        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El tamaño de página debe estar entre 1 y 100"));

        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .param("status", "CLOSED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro status no es válido"));
    }

    @Test
    @DisplayName("Un solicitante no puede crear etiquetas y una versión antigua responde 409")
    void shouldRejectUnauthorizedTagCreateAndStaleTagUpdate() throws Exception {
        String requester = login("nora@incidentflow.local", "requester123");
        String agent = login("alex@incidentflow.local", "agent123");
        long incidentId = createIncident(requester, "Etiquetar", "Detalle", "MEDIUM");

        mockMvc.perform(post("/api/tags")
                        .header("Authorization", "Bearer " + requester)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"urgente"}
                                """))
                .andExpect(status().isForbidden());

        long tagId = createTag(agent, "urgente");
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/tags")
                        .header("Authorization", "Bearer " + requester)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagIds\":[" + tagId + "],\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[0].name").value("urgente"))
                .andExpect(jsonPath("$.version").value(1));

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/tags")
                        .header("Authorization", "Bearer " + requester)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagIds\":[],\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.current.version").value(1));
    }

    private long createTag(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/tags")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long createIncident(String token, String title, String description, String severity) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"description\":\"" + description
                                + "\",\"severity\":\"" + severity + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private void tagIncident(String token, long incidentId, long tagId, long version) throws Exception {
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/tags")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagIds\":[" + tagId + "],\"version\":" + version + "}"))
                .andExpect(status().isOk());
    }

    private void assign(String token, long incidentId, long assigneeId, long teamId, long version) throws Exception {
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/assignment")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":" + assigneeId + ",\"teamId\":" + teamId
                                + ",\"version\":" + version + "}"))
                .andExpect(status().isOk());
    }

    private void changeStatus(String token, long incidentId, String status, long version) throws Exception {
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"" + status + "\",\"version\":" + version + "}"))
                .andExpect(status().isOk());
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
