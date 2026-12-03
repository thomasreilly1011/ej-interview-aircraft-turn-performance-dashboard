package org.treilly.ejinterviewaircraftturnperformancebackend.dal.api;

import java.time.LocalDateTime;
import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;

public interface TurnEventRepository {

    List<TurnEventEntity> findByAirportCodeAndFlightNumberAndEventDateTimeBetween(String airportCode, String flightNumber,
                                                                                  LocalDateTime from, LocalDateTime to);

    void saveAll(List<TurnEventEntity> turnEvents);
}
