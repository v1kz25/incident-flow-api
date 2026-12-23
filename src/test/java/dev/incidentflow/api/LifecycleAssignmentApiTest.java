package dev.incidentflow.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.incidentflow.api.repository.IncidentRepository;
import java.util.Map;
import net.minidev.json.JSONArray;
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
 * Pruebas de ciclo de vida, asignación y equipos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LifecycleAssignmentApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @BeforeEach
    void cleanIncidents() {
        incidentRepository.deleteAll();
    }

    @Test
    @DisplayName("Un agente consulta equipos y asigna responsable; el incidente muestra ambos")
    void shouldAssignTeamAndOwner_whenAgentAssignsIncident() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);

        String alexToken = login("alex@incidentflow.local", "agent123");
        Number alexId = userId(alexToken, "alex@incidentflow.local");
        Number supportId = teamId(alexToken, "Soporte");
        Number version = currentVersion(alexToken, incidentId);

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/assignment")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":" + alexId + ",\"teamId\":" + supportId
                                + ",\"version\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.email").value("alex@incidentflow.local"))
                .andExpect(jsonPath("$.team.name").value("Soporte"));

        mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.displayName").value("Alex"))
                .andExpect(jsonPath("$.team.name").value("Soporte"));
    }

    @Test
    @DisplayName("Un agente pasa el incidente de OPEN a INVESTIGATING y luego a RESOLVED")
    void shouldAdvanceStatus_whenTransitionIsAllowed() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String alexToken = login("alex@incidentflow.local", "agent123");

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("INVESTIGATING", currentVersion(alexToken, incidentId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVESTIGATING"));

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("RESOLVED", currentVersion(alexToken, incidentId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
    }

    @Test
    @DisplayName("Saltar de OPEN a RESOLVED se rechaza")
    void shouldRejectTransition_whenSkippingInvestigating() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String alexToken = login("alex@incidentflow.local", "agent123");

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("RESOLVED", currentVersion(alexToken, incidentId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No se puede pasar de OPEN a RESOLVED"));
    }

    @Test
    @DisplayName("Un requester no puede cambiar el estado ni asignar")
    void shouldForbidLifecycleChanges_whenRequesterActs() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INVESTIGATING","version":0}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/assignment")
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigneeId":1,"teamId":1,"version":0}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Asignar a un requester o a un usuario inexistente se rechaza")
    void shouldRejectAssignment_whenAssigneeIsInvalid() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String alexToken = login("alex@incidentflow.local", "agent123");
        Number noraId = userId(alexToken, "nora@incidentflow.local");
        Number version = currentVersion(alexToken, incidentId);

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/assignment")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":" + noraId + ",\"version\":" + version + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Solo se puede asignar a un agente o administrador"));

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/assignment")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":9999,\"version\":" + version + "}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe el usuario con id 9999"));
    }

    @Test
    @DisplayName("Un requester no lista usuarios, pero sí puede consultar equipos")
    void shouldRestrictUserDirectory_whenRequesterListsUsers() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + noraToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/teams")
                        .header("Authorization", "Bearer " + noraToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='Soporte')]").exists());
    }

    @Test
    @DisplayName("No se puede retroceder de INVESTIGATING a OPEN ni reabrir un RESOLVED")
    void shouldRejectTransition_whenMovingBackwardsOrReopening() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String alexToken = login("alex@incidentflow.local", "agent123");

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("INVESTIGATING", currentVersion(alexToken, incidentId))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("OPEN", currentVersion(alexToken, incidentId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No se puede pasar de INVESTIGATING a OPEN"));

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("RESOLVED", currentVersion(alexToken, incidentId))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("INVESTIGATING", currentVersion(alexToken, incidentId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No se puede pasar de RESOLVED a INVESTIGATING"));
    }

    @Test
    @DisplayName("Asignar un equipo inexistente se rechaza")
    void shouldRejectAssignment_whenTeamDoesNotExist() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String alexToken = login("alex@incidentflow.local", "agent123");

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/assignment")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamId\":9999,\"version\":" + currentVersion(alexToken, incidentId) + "}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe el equipo con id 9999"));
    }

    @Test
    @DisplayName("Un administrador también puede cambiar el estado")
    void shouldAdvanceStatus_whenAdminUpdatesIncident() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        Number incidentId = createIncident(noraToken);
        String adminToken = login("admin@incidentflow.local", "admin123");

        mockMvc.perform(patch("/api/incidents/" + incidentId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("INVESTIGATING", currentVersion(adminToken, incidentId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVESTIGATING"));
    }

    @Test
    @DisplayName("Sin token no se puede cambiar el estado")
    void shouldReturnUnauthorized_whenStatusChangeHasNoToken() throws Exception {
        mockMvc.perform(patch("/api/incidents/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INVESTIGATING","version":0}
                                """))
                .andExpect(status().isUnauthorized());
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

    private String statusBody(String status, Number version) {
        return "{\"status\":\"" + status + "\",\"version\":" + version + "}";
    }

    private Number userId(String token, String email) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return findId(result.getResponse().getContentAsString(), "email", email);
    }

    private Number teamId(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/teams")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return findId(result.getResponse().getContentAsString(), "name", name);
    }

    private Number findId(String json, String field, String value) {
        JSONArray items = JsonPath.read(json, "$");
        for (Object item : items) {
            @SuppressWarnings("unchecked")
            Map<String, Object> row = (Map<String, Object>) item;
            if (value.equals(row.get(field))) {
                return (Number) row.get("id");
            }
        }
        throw new IllegalStateException("No se encontró " + field + "=" + value);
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
