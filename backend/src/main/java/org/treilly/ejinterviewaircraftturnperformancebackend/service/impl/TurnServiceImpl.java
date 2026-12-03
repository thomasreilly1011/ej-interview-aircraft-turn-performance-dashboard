package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnService;

@Service
@RequiredArgsConstructor
public class TurnServiceImpl extends DataStoreService implements TurnService {

    private static final String FIND_ARRIVING = "find turns by status arriving between dates";
    private static final String FIND_AIRPORT_ARRIVING = "find turns by status and airport arriving between dates";
    private static final String REPLACE_FLIGHT_TURNS = "replace flight turns arriving between times";

    private final TurnRepository turnRepository;

    @Override
    public List<TurnEntity> findByStatusArrivingBetween(final TurnStatus status, final LocalDate from, final LocalDate to) {
        return query(FIND_ARRIVING, () -> turnRepository.findByStatusAndArrivalDateBetween(status, from, to));
    }

    @Override
    public List<TurnEntity> findByStatusAtAirportArrivingBetween(final TurnStatus status, final String airportCode,
                                                                 final LocalDate from, final LocalDate to) {
        return query(FIND_AIRPORT_ARRIVING,
                () -> turnRepository.findByStatusAndAirportCodeAndArrivalDateBetween(status, airportCode, from, to));
    }

    @Override
    public void replaceFlightTurnsArrivingBetween(final String airportCode, final String flightNumber, final LocalDateTime from,
                                                  final LocalDateTime to, final List<TurnEntity> turns) {
        command(REPLACE_FLIGHT_TURNS, () -> turnRepository.replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween(
                airportCode, flightNumber, from, to, turns));
    }
}
