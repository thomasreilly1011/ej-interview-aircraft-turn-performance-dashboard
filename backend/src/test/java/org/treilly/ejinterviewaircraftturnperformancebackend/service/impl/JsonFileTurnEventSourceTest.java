package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.config.props.EventSourceProperties;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.TurnEvent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.event;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class JsonFileTurnEventSourceTest {

    @Mock
    private EventSourceProperties eventSourceProperties;

    @Mock
    private JsonMapper jsonMapper;

    @Mock
    private Resource location;

    @InjectMocks
    private JsonFileTurnEventSource source;

    @Test
    @DisplayName("fetchEvents parses the configured resource into turn events")
    void parsesConfiguredResource() throws IOException {
        final InputStream inputStream = new ByteArrayInputStream(new byte[0]);
        final List<TurnEvent> events = List.of(event("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00"));
        when(eventSourceProperties.getLocation()).thenReturn(location);
        when(location.getInputStream()).thenReturn(inputStream);
        when(jsonMapper.readValue(same(inputStream), any(TypeReference.class))).thenReturn(events);

        assertThat(source.fetchEvents()).isSameAs(events);

        verify(eventSourceProperties).getLocation();
        verify(location).getInputStream();
        verify(jsonMapper).readValue(same(inputStream), any(TypeReference.class));
        verifyNoMoreInteractions(eventSourceProperties, location, jsonMapper);
    }

    @Test
    @DisplayName("fetchEvents fails with the resource location when the resource cannot be read")
    void failsWhenResourceUnreadable() throws IOException {
        when(eventSourceProperties.getLocation()).thenReturn(location);
        when(location.getInputStream()).thenThrow(new IOException("missing"));

        assertThatThrownBy(() -> source.fetchEvents())
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageStartingWith("Unable to read turn events from");

        verify(eventSourceProperties).getLocation();
        verify(location).getInputStream();
        verifyNoMoreInteractions(eventSourceProperties, location, jsonMapper);
    }
}
