package fr.cpe.sdmis.backend;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@IntegrationTest
class AccessRulesTest {

    private static final String APPLICATION_PACKAGE = "fr.cpe.sdmis";

    private static final Set<String> KEYCLOAK_ROLES =
            Set.of("operator", "administrator", "firefighter", "simulated_operator", "gateway", "simulation");
    private static final Set<String> CONTROL_ROOM = Set.of("operator", "administrator");

    private static final Map<String, Set<String>> ROLES_BY_ROUTE = Map.ofEntries(
            Map.entry("GET /api/v1/incident-types", CONTROL_ROOM),
            Map.entry("GET /api/v1/incidents", CONTROL_ROOM),
            Map.entry("GET /api/v1/incidents/{incidentId}", CONTROL_ROOM),
            Map.entry("POST /api/v1/incidents", Set.of("operator", "simulated_operator")),
            Map.entry("POST /api/v1/incidents/{incidentId}/closure", Set.of("operator")),
            Map.entry("POST /api/v1/incidents/{incidentId}/cancellation", Set.of("operator")),
            Map.entry("GET /api/v1/interventions", CONTROL_ROOM),
            Map.entry("GET /api/v1/dispatched-interventions", CONTROL_ROOM),
            Map.entry("GET /api/v1/incidents/{incidentId}/available-vehicles", Set.of("operator")),
            Map.entry("POST /api/v1/interventions", Set.of("operator")),
            Map.entry("POST /api/v1/interventions/{interventionId}/validation", Set.of("operator")),
            Map.entry("POST /api/v1/interventions/{interventionId}/rejection", Set.of("operator")),
            Map.entry("POST /api/v1/interventions/{interventionId}/cancellation", Set.of("operator")),
            Map.entry("GET /api/v1/vehicle-orders", CONTROL_ROOM),
            Map.entry("GET /api/v1/stations", CONTROL_ROOM),
            Map.entry("GET /api/v1/vehicles", CONTROL_ROOM),
            Map.entry("GET /api/v1/vehicle-types", Set.of("operator", "administrator", "firefighter")),
            Map.entry("POST /api/v1/gateway/frames", Set.of("gateway")),
            Map.entry("GET /api/v1/me", Set.of("firefighter")),
            Map.entry("GET /api/v1/vehicle-crews", CONTROL_ROOM),
            Map.entry("POST /api/v1/vehicle-crews/{assignmentId}/alert-rounds", Set.of("operator")),
            Map.entry("POST /api/v1/vehicle-crews/{assignmentId}/reduced-crew", Set.of("operator")),
            Map.entry("GET /api/v1/me/alerts", Set.of("firefighter")),
            Map.entry("GET /api/v1/me/alerts/{alertId}", Set.of("firefighter")),
            Map.entry("POST /api/v1/me/alerts/{alertId}/response", Set.of("firefighter")),
            Map.entry("PUT /api/v1/me/availability", Set.of("firefighter")),
            Map.entry("POST /api/v1/me/fcm-tokens", Set.of("firefighter")),
            Map.entry("DELETE /api/v1/me/fcm-tokens/{tokenId}", Set.of("firefighter")));

    private static final Map<String, String> REQUIRED_STATUS_FILTERS = Map.of(
            "GET /api/v1/incidents",
            "OPEN",
            "GET /api/v1/interventions",
            "PROPOSED",
            "GET /api/v1/vehicle-orders",
            "FAILED",
            "GET /api/v1/vehicle-crews",
            "ACTIVE");

    private static final Map<String, String> VALID_REQUEST_BODIES = Map.ofEntries(
            Map.entry("POST /api/v1/incidents", """
            {
              "typeCode": "HOUSE_FIRE",
              "severity": 2,
              "position": {"lat": 45.7578, "lon": 4.8320},
              "address": "Place Bellecour, 69002 Lyon"
            }
            """),
            Map.entry("POST /api/v1/incidents/{incidentId}/closure", """
            {"version": 0}
            """),
            Map.entry("POST /api/v1/incidents/{incidentId}/cancellation", """
            {"version": 0, "reason": "Doublon"}
            """),
            Map.entry("POST /api/v1/gateway/frames", """
            {"frame": "AwAqA/kHaxll6ATSAvG6", "receivedAt": "2026-12-30T10:00:00Z"}
            """),
            Map.entry("POST /api/v1/interventions", """
            {"incidentId": 1, "incidentVersion": 0, "vehicleIds": [1]}
            """),
            Map.entry("POST /api/v1/interventions/{interventionId}/validation", """
            {"version": 0, "vehicleIds": [1]}
            """),
            Map.entry("POST /api/v1/interventions/{interventionId}/rejection", """
            {"version": 0}
            """),
            Map.entry("POST /api/v1/interventions/{interventionId}/cancellation", """
            {"version": 0}
            """),
            Map.entry("POST /api/v1/me/alerts/{alertId}/response", """
            {"response": "ACCEPTED"}
            """),
            Map.entry("POST /api/v1/vehicle-crews/{assignmentId}/alert-rounds", """
            {"alertRound": 0}
            """),
            Map.entry("PUT /api/v1/me/availability", """
            {"available": true, "version": 0}
            """),
            Map.entry("POST /api/v1/me/fcm-tokens", """
            {"token": "phone", "platform": "ANDROID"}
            """));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Test
    void everyRouteDeclaresItsRoles() {
        List<HandlerMethod> applicationRoutes = requestMappingHandlerMapping.getHandlerMethods().values().stream()
                .filter(route -> route.getBeanType().getPackageName().startsWith(APPLICATION_PACKAGE))
                .toList();

        assertThat(applicationRoutes)
                .isNotEmpty()
                .allMatch(route -> route.hasMethodAnnotation(PreAuthorize.class), "declares @PreAuthorize");
    }

    @Test
    void theRolesOfEveryRouteAreListedHere() {
        List<String> applicationRoutes = requestMappingHandlerMapping.getHandlerMethods().entrySet().stream()
                .filter(route -> route.getValue().getBeanType().getPackageName().startsWith(APPLICATION_PACKAGE))
                .map(Map.Entry::getKey)
                .flatMap(route -> route.getMethodsCondition().getMethods().stream()
                        .flatMap(method -> route.getPatternValues().stream().map(path -> method + " " + path)))
                .toList();

        assertThat(applicationRoutes).containsExactlyInAnyOrderElementsOf(ROLES_BY_ROUTE.keySet());
    }

    @ParameterizedTest(name = "{1} on {0}")
    @MethodSource("refusedRolesByRoute")
    void otherRolesAreRefused(String route, String keycloakRole) throws Exception {
        String[] methodAndPath = route.split(" ");

        mockMvc.perform(request(HttpMethod.valueOf(methodAndPath[0]), methodAndPath[1], 1)
                        .param("status", REQUIRED_STATUS_FILTERS.getOrDefault(route, ""))
                        .header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST_BODIES.getOrDefault(route, ""))
                        .with(tokenWithRole(keycloakRole)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    static Stream<Arguments> refusedRolesByRoute() {
        return ROLES_BY_ROUTE.entrySet().stream()
                .flatMap(route -> KEYCLOAK_ROLES.stream()
                        .filter(keycloakRole -> !route.getValue().contains(keycloakRole))
                        .map(keycloakRole -> Arguments.of(route.getKey(), keycloakRole)));
    }

    @Test
    void healthIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void swaggerIsDisabledByDefault() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
    }

    @Test
    void pathOutsideTheApiIsRefused() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenIsRefusedWithAProblem() throws Exception {
        mockMvc.perform(get("/api/v1/vehicle-types").header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void onlyTheControlRoomApplicationIsAllowedAsBrowserOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/vehicle-types")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
        mockMvc.perform(options("/api/v1/vehicle-types")
                        .header(HttpHeaders.ORIGIN, "https://example.org")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }
}
