package org.treilly.ejinterviewaircraftturnperformancebackend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("API results for the supplied turn-events.json, checked against independently computed figures")
class SuppliedDataIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("the full week yields 28 de-duplicated turns at each of the five airports")
    void reconstructsAllTurns() throws Exception {
        mockMvc.perform(get("/api/airports/performance").param("from", "2026-08-03").param("to", "2026-08-09"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.airports[*].airportCode", contains("AMS", "BRS", "LGW", "LTN", "MAN")))
                .andExpect(jsonPath("$.airports[*].turnCount", contains(28, 28, 28, 28, 28)))
                .andExpect(jsonPath("$.airports[*].turnsMeetingSla", contains(28, 24, 27, 13, 28)))
                .andExpect(jsonPath("$.airports[*].turnsMissingSla", contains(0, 4, 1, 15, 0)))
                .andExpect(jsonPath("$.airports[*].slaCompliancePercentage", contains(100.0, 85.7, 96.4, 46.4, 100.0)))
                .andExpect(jsonPath("$.airports[*].averageTurnMinutes", contains(35.0, 34.9, 34.8, 35.1, 35.3)))
                .andExpect(jsonPath("$.airports[*].dailyPerformance", everyItem(hasSize(7))));
    }

    @Test
    @DisplayName("airport detail lists every turn with all four operations")
    void airportDetailHasCompleteTurns() throws Exception {
        mockMvc.perform(get("/api/airports/LGW/performance").param("from", "2026-08-03").param("to", "2026-08-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turns[*].flightNumber", contains("EZY8101", "EZY8102", "EZY8103", "EZY8104")))
                .andExpect(jsonPath("$.turns[*].totalTurnMinutes", contains(31.0, 35.0, 33.0, 33.0)))
                .andExpect(jsonPath("$.turns[*].operations", everyItem(hasSize(4))));
    }
}
