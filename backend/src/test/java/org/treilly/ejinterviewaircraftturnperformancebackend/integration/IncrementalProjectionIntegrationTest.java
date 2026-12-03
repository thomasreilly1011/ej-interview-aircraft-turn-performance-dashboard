package org.treilly.ejinterviewaircraftturnperformancebackend.integration;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.ingestion.ProjectTurnsCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventService;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.IN_PROGRESS;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.date;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.fullTurnRows;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("boundary")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@DisplayName("Turns projected from events arriving in separate batches after startup")
class IncrementalProjectionIntegrationTest {

    private static final String DAY = "2027-01-04";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TurnEventService turnEventService;

    @Autowired
    private TurnService turnService;

    @Autowired
    private ProjectTurnsCommand projectTurnsCommand;

    @Test
    @DisplayName("a turn is stored in progress and hidden from the API until a later batch brings its departure")
    void completesTurnAcrossBatches() throws Exception {
        final List<TurnEventEntity> events = fullTurnRows("MAN", "EZY9001", DAY);

        ingest(events.subList(0, 9));

        assertThat(turnService.findByStatusAtAirportArrivingBetween(IN_PROGRESS, "MAN", date(DAY), date(DAY)))
                .extracting(TurnEntity::getFlightNumber)
                .containsExactly("EZY9001");
        manOnDay()
                .andExpect(jsonPath("$.turnCount").value(0))
                .andExpect(jsonPath("$.turns", hasSize(0)));

        ingest(events.subList(9, 10));

        assertThat(turnService.findByStatusAtAirportArrivingBetween(IN_PROGRESS, "MAN", date(DAY), date(DAY))).isEmpty();
        manOnDay()
                .andExpect(jsonPath("$.turnCount").value(1))
                .andExpect(jsonPath("$.turnsMeetingSla").value(1))
                .andExpect(jsonPath("$.turns[*].flightNumber", contains("EZY9001")))
                .andExpect(jsonPath("$.turns[0].totalTurnMinutes").value(40.0))
                .andExpect(jsonPath("$.turns[0].slaTargetMinutes").value(42))
                .andExpect(jsonPath("$.turns[0].operations", hasSize(4)));
    }

    @Test
    @DisplayName("replaying a batch that was already ingested leaves a single turn")
    void replayedBatchDoesNotDuplicateTurns() throws Exception {
        final List<TurnEventEntity> events = fullTurnRows("MAN", "EZY9001", DAY);

        ingest(events);
        ingest(events);

        manOnDay()
                .andExpect(jsonPath("$.turnCount").value(1))
                .andExpect(jsonPath("$.turns[*].flightNumber", contains("EZY9001")));
    }

    private void ingest(final List<TurnEventEntity> batch) {
        turnEventService.saveAll(batch);
        projectTurnsCommand.execute(batch);
    }

    private ResultActions manOnDay() throws Exception {
        return mockMvc.perform(get("/api/airports/MAN/performance").param("from", DAY).param("to", DAY))
                .andExpect(status().isOk());
    }
}
