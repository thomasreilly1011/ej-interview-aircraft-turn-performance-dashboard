package org.treilly.ejinterviewaircraftturnperformancebackend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("boundary")
@DisplayName("API behaviour at the boundaries of ASSIGNMENT.md, against a hand-built shuffled fixture with duplicates")
class BoundaryIntegrationTest {

    private static final String SLAS = "/api/airports/slas";
    private static final String NETWORK = "/api/airports/performance";
    private static final String AIRPORT = "/api/airports/{airportCode}/performance";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET slas returns all five configured SLA definitions")
    void returnsAllSlas() throws Exception {
        mockMvc.perform(get(SLAS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].airportCode", contains("LGW", "LTN", "MAN", "BRS", "AMS")))
                .andExpect(jsonPath("$[*].targetTurnMinutes", contains(40, 35, 42, 38, 45)));
    }

    @Test
    @DisplayName("network performance includes only airports with complete turns arriving inside the inclusive range")
    void networkIncludesOnlyAirportsWithTurns() throws Exception {
        network("2026-08-03", "2026-08-05")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-08-03"))
                .andExpect(jsonPath("$.to").value("2026-08-05"))
                .andExpect(jsonPath("$.airports[*].airportCode", contains("LGW", "LTN")));
    }

    @Test
    @DisplayName("network summary counts the SLA-equal turn as met, the reused flight number as a second turn and the midnight turn on its arrival date")
    void networkSummaryCalculations() throws Exception {
        network("2026-08-03", "2026-08-05")
                .andExpect(jsonPath("$.airports[0].turnCount").value(3))
                .andExpect(jsonPath("$.airports[0].averageTurnMinutes").value(37.0))
                .andExpect(jsonPath("$.airports[0].turnsMeetingSla").value(2))
                .andExpect(jsonPath("$.airports[0].turnsMissingSla").value(1))
                .andExpect(jsonPath("$.airports[0].slaCompliancePercentage").value(66.7))
                .andExpect(jsonPath("$.airports[0].dailyPerformance[*].date", contains("2026-08-03", "2026-08-04", "2026-08-05")))
                .andExpect(jsonPath("$.airports[0].dailyPerformance[*].turnCount", contains(1, 1, 1)))
                .andExpect(jsonPath("$.airports[0].dailyPerformance[*].averageTurnMinutes", contains(40.0, 41.0, 30.0)))
                .andExpect(jsonPath("$.airports[0].dailyPerformance[*].slaCompliancePercentage", contains(100.0, 0.0, 100.0)));
    }

    @Test
    @DisplayName("network summary leaves out a turn that never departed")
    void networkExcludesIncompleteTurn() throws Exception {
        network("2026-08-03", "2026-08-05")
                .andExpect(jsonPath("$.airports[1].airportCode").value("LTN"))
                .andExpect(jsonPath("$.airports[1].turnCount").value(1))
                .andExpect(jsonPath("$.airports[1].averageTurnMinutes").value(35.0))
                .andExpect(jsonPath("$.airports[1].slaCompliancePercentage").value(100.0));
    }

    @Test
    @DisplayName("a single-day range where from equals to returns only that day's turns")
    void singleDayRange() throws Exception {
        airport("LGW", "2026-08-04", "2026-08-04")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnCount").value(1))
                .andExpect(jsonPath("$.turns[0].flightNumber").value("EZY1"))
                .andExpect(jsonPath("$.turns[0].arrivalDateTime").value("2026-08-04T06:00:00"))
                .andExpect(jsonPath("$.turns[0].totalTurnMinutes").value(41.0))
                .andExpect(jsonPath("$.turns[0].metSla").value(false));
    }

    @Test
    @DisplayName("a valid range with no turns returns 200 with an empty airports list")
    void emptyNetworkRange() throws Exception {
        network("2026-08-10", "2026-08-12")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.airports", empty()));
    }

    @Test
    @DisplayName("airport detail returns every turn in arrival order with SLA target, verdict and operations in lifecycle order")
    void airportDetail() throws Exception {
        airport("LGW", "2026-08-03", "2026-08-05")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.airportCode").value("LGW"))
                .andExpect(jsonPath("$.from").value("2026-08-03"))
                .andExpect(jsonPath("$.to").value("2026-08-05"))
                .andExpect(jsonPath("$.turnCount").value(3))
                .andExpect(jsonPath("$.turns[*].arrivalDateTime", contains("2026-08-03T06:00:00", "2026-08-04T06:00:00", "2026-08-05T23:50:00")))
                .andExpect(jsonPath("$.turns[*].slaTargetMinutes", contains(40, 40, 40)))
                .andExpect(jsonPath("$.turns[*].metSla", contains(true, false, true)))
                .andExpect(jsonPath("$.turns[0].departureDateTime").value("2026-08-03T06:40:00"))
                .andExpect(jsonPath("$.turns[0].totalTurnMinutes").value(40.0))
                .andExpect(jsonPath("$.turns[0].operations[*].eventType",
                        contains("aircraftUnloading", "aircraftCleaning", "aircraftLoading", "departurePreparation")))
                .andExpect(jsonPath("$.turns[0].operations[*].durationMinutes", contains(8.0, 7.0, 11.0, 7.0)))
                .andExpect(jsonPath("$.turns[0].operations[0].startedAt").value("2026-08-03T06:02:00"))
                .andExpect(jsonPath("$.turns[0].operations[0].completedAt").value("2026-08-03T06:10:00"));
    }

    @Test
    @DisplayName("a turn crossing midnight keeps its arrival date and is measured across the date change")
    void midnightTurn() throws Exception {
        airport("LGW", "2026-08-05", "2026-08-05")
                .andExpect(jsonPath("$.turnCount").value(1))
                .andExpect(jsonPath("$.turns[0].departureDateTime").value("2026-08-06T00:20:00"))
                .andExpect(jsonPath("$.turns[0].totalTurnMinutes").value(30.0))
                .andExpect(jsonPath("$.dailyPerformance[*].date", contains("2026-08-05")));
    }

    @Test
    @DisplayName("turns arriving the day before 'from' or the day after 'to' are excluded")
    void excludesTurnsOutsideRange() throws Exception {
        airport("LGW", "2026-08-03", "2026-08-05")
                .andExpect(jsonPath("$.turns[*].flightNumber", contains("EZY1", "EZY1", "EZY2")));
    }

    @Test
    @DisplayName("operation durations keep partial minutes")
    void partialMinuteOperation() throws Exception {
        airport("LTN", "2026-08-03", "2026-08-03")
                .andExpect(jsonPath("$.turns[0].operations[0].durationMinutes").value(6.5));
    }

    @Test
    @DisplayName("a turn over its SLA target by one minute is missed")
    void missedSlaTurn() throws Exception {
        airport("BRS", "2026-08-09", "2026-08-09")
                .andExpect(jsonPath("$.turnCount").value(1))
                .andExpect(jsonPath("$.turnsMissingSla").value(1))
                .andExpect(jsonPath("$.slaCompliancePercentage").value(0.0))
                .andExpect(jsonPath("$.turns[0].slaTargetMinutes").value(38))
                .andExpect(jsonPath("$.turns[0].totalTurnMinutes").value(39.0))
                .andExpect(jsonPath("$.turns[0].metSla").value(false));
    }

    @Test
    @DisplayName("a known airport with no turns returns 200 with zero counts and empty collections")
    void knownAirportWithoutTurns() throws Exception {
        airport("MAN", "2026-08-03", "2026-08-05")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.airportCode").value("MAN"))
                .andExpect(jsonPath("$.turnCount").value(0))
                .andExpect(jsonPath("$.averageTurnMinutes").value(0.0))
                .andExpect(jsonPath("$.turnsMeetingSla").value(0))
                .andExpect(jsonPath("$.turnsMissingSla").value(0))
                .andExpect(jsonPath("$.slaCompliancePercentage").value(0.0))
                .andExpect(jsonPath("$.dailyPerformance", empty()))
                .andExpect(jsonPath("$.turns", empty()));
    }

    @Test
    @DisplayName("an unknown airport code returns 404 with a descriptive error")
    void unknownAirport() throws Exception {
        airport("XXX", "2026-08-03", "2026-08-05")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message", containsString("'XXX'")))
                .andExpect(jsonPath("$.path").value("/api/airports/XXX/performance"));
    }

    @Test
    @DisplayName("airport codes are case-sensitive, so a lowercase code returns 404")
    void lowercaseAirport() throws Exception {
        airport("lgw", "2026-08-03", "2026-08-05").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("'from' after 'to' returns 400 on both performance endpoints")
    void reversedRange() throws Exception {
        network("2026-08-05", "2026-08-03")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'from' (2026-08-05) must not be after 'to' (2026-08-03)"));
        airport("LGW", "2026-08-05", "2026-08-03").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("a missing 'from' or 'to' parameter returns 400 naming the parameter")
    void missingParameters() throws Exception {
        mockMvc.perform(get(NETWORK).param("to", "2026-08-05"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'from' must not be null"));
        mockMvc.perform(get(AIRPORT, "LGW").param("from", "2026-08-03"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'to' must not be null"));
    }

    @Test
    @DisplayName("dates that are not valid YYYY-MM-DD values return 400")
    void malformedDates() throws Exception {
        network("2026-13-01", "2026-08-05")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'from' has invalid value '2026-13-01', expected format YYYY-MM-DD"));
        network("2026-08-03", "05/08/2026").andExpect(status().isBadRequest());
        airport("LGW", "2026-8-3", "2026-08-05").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("unsupported methods return 405 and unknown paths return 404")
    void unsupportedRequests() throws Exception {
        mockMvc.perform(post(SLAS)).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(get("/api/unknown")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("the configured frontend origin is allowed by CORS")
    void allowsFrontendOrigin() throws Exception {
        mockMvc.perform(get(SLAS).header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    private ResultActions network(final String from, final String to) throws Exception {
        return mockMvc.perform(get(NETWORK).param("from", from).param("to", to));
    }

    private ResultActions airport(final String airportCode, final String from, final String to) throws Exception {
        return mockMvc.perform(get(AIRPORT, airportCode).param("from", from).param("to", to));
    }
}
