package org.treilly.ejinterviewaircraftturnperformancebackend.dal.impl;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.stereotype.Repository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnEventRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;

@Repository
public class InMemoryTurnEventRepository implements TurnEventRepository {

    private final Map<String, TurnEventEntity> rowsByEventId = new HashMap<>();
    private final Map<FlightKey, NavigableMap<LocalDateTime, Set<String>>> eventIdsByFlightAndTime = new HashMap<>();

    @Override
    public synchronized List<TurnEventEntity> findByAirportCodeAndFlightNumberAndEventDateTimeBetween(
            final String airportCode, final String flightNumber, final LocalDateTime from, final LocalDateTime to) {
        return eventIdsByFlightAndTime.getOrDefault(new FlightKey(airportCode, flightNumber), Collections.emptyNavigableMap())
                .subMap(from, true, to, true)
                .values().stream()
                .flatMap(Set::stream)
                .map(rowsByEventId::get)
                .toList();
    }

    @Override
    public synchronized void saveAll(final List<TurnEventEntity> turnEvents) {
        turnEvents.forEach(this::save);
    }

    private void save(final TurnEventEntity row) {
        Optional.ofNullable(rowsByEventId.put(row.getEventId(), row)).ifPresent(this::removeFromIndex);
        addToIndex(row);
    }

    private void addToIndex(final TurnEventEntity row) {
        eventIdsByFlightAndTime.computeIfAbsent(FlightKey.of(row), key -> new TreeMap<>())
                .computeIfAbsent(row.getEventDateTime(), time -> new LinkedHashSet<>())
                .add(row.getEventId());
    }

    private void removeFromIndex(final TurnEventEntity row) {
        Optional.ofNullable(eventIdsByFlightAndTime.get(FlightKey.of(row)))
                .map(eventIdsByTime -> eventIdsByTime.get(row.getEventDateTime()))
                .ifPresent(eventIds -> eventIds.remove(row.getEventId()));
    }

    private record FlightKey(String airportCode, String flightNumber) {

        private static FlightKey of(final TurnEventEntity row) {
            return new FlightKey(row.getAirportCode(), row.getFlightNumber());
        }
    }
}
