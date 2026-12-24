package dev.incidentflow.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.incidentflow.api.repository.IncidentRepository;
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
 * Pruebas de comentarios, cronología y autorización.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CommentsAndTimelineApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @BeforeEach
    void cleanIncidents() {
        incidentRepository.deleteAll();
    }

    @Test
    @DisplayName("Un comentario válido aparece en el incidente y en la cronología")
    void shouldShowComment_whenBodyIsValid() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");
        long incidentId = createIncident(token);

        mockMvc.perform(post("/api/incidents/" + incidentId + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Ya estamos revisando los logs"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value("Ya estamos revisando los logs"))
                .andExpect(jsonPath("$.author.email").value("nora@incidentflow.local"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mockMvc.perform(get("/api/incidents/" + incidentId + "/comments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].body").value("Ya estamos revisando los logs"));

        mockMvc.perform(get("/api/incidents/" + incidentId + "/timeline")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("CREATED"))
                .andExpect(jsonPath("$[1].type").value("COMMENT_ADDED"))
                .andExpect(jsonPath("$[1].actor.email").value("nora@incidentflow.local"))
                .andExpect(jsonPath("$[1].commentId").isNumber());
    }

    @Test
    @DisplayName("La cronología registra cambios de estado y asignación en orden")
    void shouldRecordStatusAndAssignment_inChronologicalOrder() throws Exception {
        String requester = login("nora@incidentflow.local", "requester123");
        String agent = login("alex@incidentflow.local", "agent123");
        long incidentId = createIncident(requester);
        long alexId = userAccountRepository.findByEmailIgnoreCase("alex@incidentflow.local").orElseThrow().getId();

        mockMvc.perform(post("/api/incidents/" + incidentId + "/comments")
                        .header("Authorization", "Bearer " + requester)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Primer comentario"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INVESTIGATING","version":0}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/assignment")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":" + alexId + ",\"version\":1}"))
                .andExpect(status().isOk());

        MvcResult timeline = mockMvc.perform(get("/api/incidents/" + incidentId + "/timeline")
                        .header("Authorization", "Bearer " + agent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andReturn();

        String body = timeline.getResponse().getContentAsString();
        assertThat(JsonPath.<String>read(body, "$[0].type")).isEqualTo("CREATED");
        assertThat(JsonPath.<String>read(body, "$[1].type")).isEqualTo("COMMENT_ADDED");
        assertThat(JsonPath.<String>read(body, "$[2].type")).isEqualTo("STATUS_CHANGED");
        assertThat(JsonPath.<String>read(body, "$[3].type")).isEqualTo("ASSIGNMENT_CHANGED");
        assertThat(JsonPath.<String>read(body, "$[2].actor.email")).isEqualTo("alex@incidentflow.local");
        assertThat(JsonPath.<String>read(body, "$[2].summary")).contains("INVESTIGATING");
    }

    @Test
    @DisplayName("Un comentario vacío o demasiado largo se rechaza")
    void shouldReturnBadRequest_whenCommentIsInvalid() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");
        long incidentId = createIncident(token);

        mockMvc.perform(post("/api/incidents/" + incidentId + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("comentario")));

        String tooLong = "a".repeat(4001);
        mockMvc.perform(post("/api/incidents/" + incidentId + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Un solicitante no puede comentar ni leer la cronología de un incidente ajeno")
    void shouldHideForeignIncident_whenRequesterHasNoAccess() throws Exception {
        String nora = login("nora@incidentflow.local", "requester123");
        String agent = login("alex@incidentflow.local", "agent123");
        long incidentId = createIncident(agent);

        mockMvc.perform(post("/api/incidents/" + incidentId + "/comments")
                        .header("Authorization", "Bearer " + nora)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"No debería verse"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/incidents/" + incidentId + "/timeline")
                        .header("Authorization", "Bearer " + nora))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Sin token no se pueden publicar comentarios")
    void shouldReturnUnauthorized_whenCommentingWithoutToken() throws Exception {
        mockMvc.perform(post("/api/incidents/1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Hola"}
                                """))
                .andExpect(status().isUnauthorized());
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
