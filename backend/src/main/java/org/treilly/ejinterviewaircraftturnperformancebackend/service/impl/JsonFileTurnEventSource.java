package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.config.props.EventSourceProperties;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.TurnEvent;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventSource;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.EVENTS_FETCHED;

@Slf4j
@Service
@RequiredArgsConstructor
public class JsonFileTurnEventSource implements TurnEventSource {

    private static final TypeReference<List<TurnEvent>> TURN_EVENT_LIST = new TypeReference<>() {
    };
    private static final String READ_FAILURE = "Unable to read turn events from %s";

    private final EventSourceProperties eventSourceProperties;
    private final JsonMapper jsonMapper;

    @Override
    public List<TurnEvent> fetchEvents() {
        final Resource location = eventSourceProperties.getLocation();
        final List<TurnEvent> events = read(location);
        log.info(EVENTS_FETCHED, events.size(), location);
        return events;
    }

    private List<TurnEvent> read(final Resource location) {
        try (InputStream inputStream = location.getInputStream()) {
            return jsonMapper.readValue(inputStream, TURN_EVENT_LIST);
        } catch (final IOException exception) {
            throw new UncheckedIOException(READ_FAILURE.formatted(location), exception);
        }
    }
}
