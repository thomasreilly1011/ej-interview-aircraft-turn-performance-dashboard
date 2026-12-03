package org.treilly.ejinterviewaircraftturnperformancebackend.dal.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.springframework.stereotype.Repository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus;

@Repository
public class InMemoryTurnRepository implements TurnRepository {

    private static final Comparator<TurnEntity> ARRIVAL_ORDER = Comparator.comparing(TurnEntity::getArrivalDateTime)
            .thenComparing(TurnEntity::getAirportCode)
            .thenComparing(TurnEntity::getFlightNumber);

    private final Map<TurnKey, TurnEntity> rowsByKey = new HashMap<>();
    private final NavigableMap<LocalDate, Set<TurnKey>> keysByArrivalDate = new TreeMap<>();

    @Override
    public synchronized List<TurnEntity> findByStatusAndArrivalDateBetween(final TurnStatus status, final LocalDate from,
                                                                           final LocalDate to) {
        return rowsArrivingBetween(from, to)
                .filter(row -> row.getStatus() == status)
                .sorted(ARRIVAL_ORDER)
                .toList();
    }

    @Override
    public synchronized List<TurnEntity> findByStatusAndAirportCodeAndArrivalDateBetween(final TurnStatus status,
                                                                                         final String airportCode,
                                                                                         final LocalDate from,
                                                                                         final LocalDate to) {
        return rowsArrivingBetween(from, to)
                .filter(row -> row.getStatus() == status && row.getAirportCode().equals(airportCode))
                .sorted(ARRIVAL_ORDER)
                .toList();
    }

    @Override
    public synchronized void replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween(final String airportCode,
                                                                                         final String flightNumber,
                                                                                         final LocalDateTime from,
                                                                                         final LocalDateTime to,
                                                                                         final List<TurnEntity> turns) {
        keysArrivingBetween(from.toLocalDate(), to.toLocalDate())
                .filter(key -> key.belongsTo(airportCode, flightNumber) && key.arrivesBetween(from, to))
                .toList()
                .forEach(this::delete);
        turns.forEach(this::insert);
    }

    private Stream<TurnEntity> rowsArrivingBetween(final LocalDate from, final LocalDate to) {
        return keysArrivingBetween(from, to).map(rowsByKey::get);
    }

    private Stream<TurnKey> keysArrivingBetween(final LocalDate from, final LocalDate to) {
        return keysByArrivalDate.subMap(from, true, to, true).values().stream().flatMap(Set::stream);
    }

    private void insert(final TurnEntity row) {
        final TurnKey key = TurnKey.of(row);
        rowsByKey.put(key, row);
        keysByArrivalDate.computeIfAbsent(key.arrivalDateTime().toLocalDate(), date -> new LinkedHashSet<>()).add(key);
    }

    private void delete(final TurnKey key) {
        rowsByKey.remove(key);
        keysByArrivalDate.get(key.arrivalDateTime().toLocalDate()).remove(key);
    }

    private record TurnKey(String airportCode, String flightNumber, LocalDateTime arrivalDateTime) {

        private static TurnKey of(final TurnEntity row) {
            return new TurnKey(row.getAirportCode(), row.getFlightNumber(), row.getArrivalDateTime());
        }

        private boolean belongsTo(final String airport, final String flight) {
            return airportCode.equals(airport) && flightNumber.equals(flight);
        }

        private boolean arrivesBetween(final LocalDateTime from, final LocalDateTime to) {
            return !arrivalDateTime.isBefore(from) && !arrivalDateTime.isAfter(to);
        }
    }
}
