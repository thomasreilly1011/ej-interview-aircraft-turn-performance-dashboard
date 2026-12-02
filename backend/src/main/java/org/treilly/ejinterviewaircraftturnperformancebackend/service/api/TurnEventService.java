package org.treilly.ejinterviewaircraftturnperformancebackend.service.api;

import java.time.LocalDateTime;
import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;

public interface TurnEventService {

    List<TurnEventEntity> findFlightEventsBetween(String airportCode, String flightNumber, LocalDateTime from, LocalDateTime to);

    void saveAll(List<TurnEventEntity> turnEvents);
}
