package dev.incidentflow.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.incidentflow.api.repository.IncidentRepository;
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
 * Pruebas de concurrencia, permisos y regresión de los flujos principales.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ConcurrencyAndSecurityApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @BeforeEach
    void cleanIncidents() {
        incidentRepository.deleteAll();
    }

    @Test
    @DisplayName("Una edición desactualizada responde 409 y no sobrescribe el cambio previo")
    void shouldRejectStaleEdit_whenVersionIsOutdated() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        Number version = currentVersion(noraToken, incidentId);

        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Título de Nora", "Primera edición", "HIGH", version)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Título de Nora"))
                .andExpect(jsonPath("$.version").value(version.longValue() + 1));

        String alexToken = login("alex@incidentflow.local", "agent123");
        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Título de Alex", "Edición concurrente", "CRITICAL", version)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "El incidente cambió desde la última lectura. Recarga los datos e inténtalo de nuevo."))
                .andExpect(jsonPath("$.current.title").value("Título de Nora"))
                .andExpect(jsonPath("$.current.version").value(version.longValue() + 1));

        mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Título de Nora"))
                .andExpect(jsonPath("$.description").value("Primera edición"));

        assertThat(incidentRepository.findById(incidentId.longValue()))
                .get()
                .extracting(incident -> incident.getTitle())
                .isEqualTo("Título de Nora");
    }

    @Test
    @DisplayName("Un cambio de estado con versión antigua no pisa el estado actual")
    void shouldRejectStaleStatusChange_whenVersionIsOutdated() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String alexToken = login("alex@incidentflow.local", "agent123");
        Number version = currentVersion(alexToken, incidentId);

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INVESTIGATING\",\"version\":" + version + "}"))
                .andExpect(status().isOk());

        String adminToken = login("admin@incidentflow.local", "admin123");
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INVESTIGATING\",\"version\":" + version + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.current.status").value("INVESTIGATING"));
    }

    @Test
    @DisplayName("Tras un conflicto el cliente puede recargar y reintentar")
    void shouldAllowRetry_whenClientReloadsAfterConflict() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        Number staleVersion = currentVersion(noraToken, incidentId);

        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Primera", "Cambio inicial", "MEDIUM", staleVersion)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Segunda", "Reintento con versión vieja", "LOW", staleVersion)))
                .andExpect(status().isConflict());

        Number freshVersion = currentVersion(noraToken, incidentId);
        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Segunda", "Reintento con versión actual", "LOW", freshVersion)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Segunda"))
                .andExpect(jsonPath("$.description").value("Reintento con versión actual"));
    }

    @Test
    @DisplayName("Un requester no edita el incidente de otra persona")
    void shouldHideForeignIncident_whenRequesterEditsSomeoneElses() throws Exception {
        String alexToken = login("alex@incidentflow.local", "agent123");
        Number incidentId = createIncident(alexToken);
        String noraToken = login("nora@incidentflow.local", "requester123");

        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Intrusión", "No debería aplicar", "LOW", 0)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Sin token no se puede editar un incidente")
    void shouldReturnUnauthorized_whenEditHasNoToken() throws Exception {
        mockMvc.perform(patch("/api/incidents/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Sin sesión", "No autorizado", "LOW", 0)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Una edición sin versión se rechaza")
    void shouldReturnBadRequest_whenVersionIsMissing() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);

        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Sin versión","description":"Falta version","severity":"LOW"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("versión")));
    }

    @Test
    @DisplayName("No se edita el contenido de un incidente resuelto")
    void shouldRejectEdit_whenIncidentIsResolved() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String alexToken = login("alex@incidentflow.local", "agent123");

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INVESTIGATING\",\"version\":"
                                + currentVersion(alexToken, incidentId) + "}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"version\":"
                                + currentVersion(alexToken, incidentId) + "}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editBody("Tarde", "Ya resuelto", "LOW", currentVersion(alexToken, incidentId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No se puede editar un incidente resuelto"));
    }

    @Test
    @DisplayName("El flujo principal de acceso, alta, asignación y cierre sigue funcionando")
    void shouldKeepMainFlowWorking_whenConcurrencyControlsAreEnabled() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);

        mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.version").value(0));

        String alexToken = login("alex@incidentflow.local", "agent123");
        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INVESTIGATING\",\"version\":"
                                + currentVersion(alexToken, incidentId) + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVESTIGATING"));

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"version\":"
                                + currentVersion(alexToken, incidentId) + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
    }

    private Number createIncident(String token) throws Exception {
        MvcResult created = mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Caída del portal","description":"El login no responde","severity":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(created.getResponse().getContentAsString(), "$.id");
    }

    private Number currentVersion(String token, Number incidentId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.version");
    }

    private String editBody(String title, String description, String severity, Number version) {
        return "{\"title\":\"" + title + "\",\"description\":\"" + description
                + "\",\"severity\":\"" + severity + "\",\"version\":" + version + "}";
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
