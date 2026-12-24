package dev.incidentflow.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
 * Pruebas de acceso, roles y alta de incidentes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccessAndIncidentApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository incidentRepository;

    @BeforeEach
    void cleanIncidents() {
        incidentRepository.deleteAll();
    }

    @Test
    @DisplayName("Un usuario autorizado inicia sesión, crea un incidente OPEN y lo consulta")
    void shouldCreateAndReadOpenIncident_whenRequesterIsAuthenticated() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");

        MvcResult created = mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Caída del portal","description":"El login no responde","severity":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.title").value("Caída del portal"))
                .andExpect(jsonPath("$.reporter.email").value("nora@incidentflow.local"))
                .andReturn();

        Number incidentId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.severity").value("HIGH"));

        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("Una petición sin autorización no accede a los incidentes")
    void shouldReturnUnauthorized_whenRequestHasNoToken() throws Exception {
        mockMvc.perform(get("/api/incidents"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Debes iniciar sesión para acceder a este recurso"));
    }

    @Test
    @DisplayName("Unas credenciales incorrectas no emiten token")
    void shouldReturnUnauthorized_whenPasswordIsWrong() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nora@incidentflow.local","password":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos"));
    }

    @Test
    @DisplayName("Una entrada inválida devuelve errores comprensibles")
    void shouldReturnBadRequest_whenIncidentPayloadIsInvalid() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");

        mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","description":"","severity":null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("título")))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("descripción")));
    }

    @Test
    @DisplayName("Un requester no consulta el incidente de otra persona")
    void shouldHideForeignIncident_whenRequesterIsNotTheReporter() throws Exception {
        String alexToken = login("alex@incidentflow.local", "agent123");
        MvcResult created = mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + alexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Fallo interno","description":"Solo agentes","severity":"LOW"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number incidentId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        String noraToken = login("nora@incidentflow.local", "requester123");
        mockMvc.perform(get("/api/incidents/" + incidentId)
                        .header("Authorization", "Bearer " + noraToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un agente consulta los incidentes creados por otros usuarios")
    void shouldListAllIncidents_whenAgentIsAuthenticated() throws Exception {
        String noraToken = login("nora@incidentflow.local", "requester123");
        mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + noraToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Lentitud","description":"La búsqueda tarda","severity":"MEDIUM"}
                                """))
                .andExpect(status().isCreated());

        String alexToken = login("alex@incidentflow.local", "agent123");
        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer " + alexToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("El login válido devuelve el rol de la cuenta")
    void shouldReturnRole_whenLoginSucceeds() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@incidentflow.local","password":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    @DisplayName("El incidente queda persistido")
    void shouldPersistIncident_whenCreateSucceeds() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");
        mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Persistencia","description":"Debe quedar en base","severity":"CRITICAL"}
                                """))
                .andExpect(status().isCreated());

        assertThat(incidentRepository.findAll()).hasSize(1);
        assertThat(incidentRepository.findAll().getFirst().getTitle()).isEqualTo("Persistencia");
    }

    @Test
    @DisplayName("Un token inválido no accede a los incidentes")
    void shouldReturnUnauthorized_whenTokenIsInvalid() throws Exception {
        mockMvc.perform(get("/api/incidents")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Debes iniciar sesión para acceder a este recurso"));
    }

    @Test
    @DisplayName("El usuario autenticado consulta su propia cuenta")
    void shouldReturnCurrentUser_whenTokenIsValid() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nora@incidentflow.local"))
                .andExpect(jsonPath("$.role").value("REQUESTER"));
    }

    @Test
    @DisplayName("Un login incompleto devuelve errores de validación")
    void shouldReturnBadRequest_whenLoginPayloadIsInvalid() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"no-es-un-correo","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("correo")))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("contraseña")));
    }

    @Test
    @DisplayName("Una severidad desconocida se rechaza con un mensaje comprensible")
    void shouldReturnBadRequest_whenSeverityIsUnknown() throws Exception {
        String token = login("nora@incidentflow.local", "requester123");

        mockMvc.perform(post("/api/incidents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Fallo","description":"Detalle","severity":"URGENT"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La petición no tiene un formato válido"));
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
