package dev.incidentflow.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
 * Pruebas de dashboard y postmortem.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardAndPostmortemApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @BeforeEach
    void cleanIncidents() {
        incidentRepository.deleteAll();
    }

    @Test
    @DisplayName("El dashboard refleja cifras conocidas y respeta el filtro")
    void shouldMatchKnownCounts_whenDashboardIsFiltered() throws Exception {
        String agent = login("alex@incidentflow.local", "agent123");
        long openHigh = createIncident(agent, "Alto abierto", "Detalle", "HIGH");
        createIncident(agent, "Bajo abierto", "Detalle", "LOW");
        long resolved = createIncident(agent, "Ya resuelto", "Detalle", "MEDIUM");
        changeStatus(agent, resolved, "INVESTIGATING", 0);
        changeStatus(agent, resolved, "RESOLVED", 1);

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + agent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.byStatus.OPEN").value(2))
                .andExpect(jsonPath("$.byStatus.INVESTIGATING").value(0))
                .andExpect(jsonPath("$.byStatus.RESOLVED").value(1))
                .andExpect(jsonPath("$.bySeverity.HIGH").value(1))
                .andExpect(jsonPath("$.bySeverity.LOW").value(1))
                .andExpect(jsonPath("$.bySeverity.MEDIUM").value(1))
                .andExpect(jsonPath("$.bySeverity.CRITICAL").value(0))
                .andExpect(jsonPath("$.unassigned").value(3))
                .andExpect(jsonPath("$.resolvedWithoutPostmortem").value(1))
                .andExpect(jsonPath("$.withPostmortem").value(0));

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + agent)
                        .param("severity", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.byStatus.OPEN").value(1));

        mockMvc.perform(put("/api/incidents/" + resolved + "/postmortem")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"Checkout caído","cause":"Timeout de pagos","actions":"Añadir reintento","version":0}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + agent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.withPostmortem").value(1))
                .andExpect(jsonPath("$.resolvedWithoutPostmortem").value(0));

        mockMvc.perform(get("/api/incidents/" + openHigh)
                        .header("Authorization", "Bearer " + agent))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Sin incidentes el dashboard devuelve ceros")
    void shouldReturnZeros_whenThereAreNoIncidents() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.byStatus.OPEN").value(0))
                .andExpect(jsonPath("$.unassigned").value(0))
                .andExpect(jsonPath("$.withPostmortem").value(0));
    }

    @Test
    @DisplayName("Un incidente resuelto admite guardar y consultar su postmortem")
    void shouldSaveAndReadPostmortem_whenIncidentIsResolved() throws Exception {
        String requester = login("nora@incidentflow.local", "requester123");
        String agent = login("alex@incidentflow.local", "agent123");
        long incidentId = createIncident(requester, "Caída", "Detalle", "CRITICAL");
        changeStatus(agent, incidentId, "INVESTIGATING", 0);
        changeStatus(agent, incidentId, "RESOLVED", 1);

        mockMvc.perform(get("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + requester))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Este incidente aún no tiene postmortem: " + incidentId));

        mockMvc.perform(put("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"Usuarios sin acceso","cause":"Certificado caducado","actions":"Renovar y monitorizar","version":0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.impact").value("Usuarios sin acceso"))
                .andExpect(jsonPath("$.cause").value("Certificado caducado"))
                .andExpect(jsonPath("$.actions").value("Renovar y monitorizar"))
                .andExpect(jsonPath("$.version").value(0));

        mockMvc.perform(get("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + requester))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actions").value("Renovar y monitorizar"));
    }

    @Test
    @DisplayName("No se puede guardar postmortem si el incidente no está resuelto o faltan datos")
    void shouldRejectPostmortem_whenIncidentIsOpenOrPayloadIsInvalid() throws Exception {
        String agent = login("alex@incidentflow.local", "agent123");
        String requester = login("nora@incidentflow.local", "requester123");
        long incidentId = createIncident(agent, "Abierto", "Detalle", "LOW");

        mockMvc.perform(put("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"Impacto","cause":"Causa","actions":"Acción","version":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Solo se puede documentar el postmortem de un incidente resuelto"));

        changeStatus(agent, incidentId, "INVESTIGATING", 0);
        changeStatus(agent, incidentId, "RESOLVED", 1);

        mockMvc.perform(put("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"","cause":"Causa","actions":"Acción","version":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("impacto")));

        mockMvc.perform(put("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + requester)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"Impacto","cause":"Causa","actions":"Acción","version":0}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Una versión antigua del postmortem responde 409")
    void shouldReturnConflict_whenPostmortemVersionIsStale() throws Exception {
        String agent = login("alex@incidentflow.local", "agent123");
        long incidentId = createIncident(agent, "Resuelto", "Detalle", "HIGH");
        changeStatus(agent, incidentId, "INVESTIGATING", 0);
        changeStatus(agent, incidentId, "RESOLVED", 1);

        mockMvc.perform(put("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"Impacto","cause":"Causa","actions":"Acción","version":0}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"Otro","cause":"Causa","actions":"Acción","version":0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        mockMvc.perform(put("/api/incidents/" + incidentId + "/postmortem")
                        .header("Authorization", "Bearer " + agent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"impact":"Tarde","cause":"Causa","actions":"Acción","version":0}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.current.version").value(1))
                .andExpect(jsonPath("$.current.impact").value("Otro"));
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
