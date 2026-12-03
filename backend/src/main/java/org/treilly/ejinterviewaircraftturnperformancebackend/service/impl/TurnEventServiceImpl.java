package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnEventRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventService;

@Service
@RequiredArgsConstructor
public class TurnEventServiceImpl extends DataStoreService implements TurnEventService {

    private static final String FIND_FLIGHT_EVENTS = "find flight turn events between times";
    private static final String SAVE_ALL = "save turn events";

    private final TurnEventRepository turnEventRepository;

    @Override
    public List<TurnEventEntity> findFlightEventsBetween(final String airportCode, final String flightNumber,
                                                         final LocalDateTime from, final LocalDateTime to) {
        return query(FIND_FLIGHT_EVENTS,
                () -> turnEventRepository.findByAirportCodeAndFlightNumberAndEventDateTimeBetween(airportCode, flightNumber, from, to));
    }

    @Override
    public void saveAll(final List<TurnEventEntity> turnEvents) {
        command(SAVE_ALL, () -> turnEventRepository.saveAll(turnEvents));
    }
}
