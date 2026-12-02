package org.treilly.ejinterviewaircraftturnperformancebackend.service.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus;

public interface TurnService {

    List<TurnEntity> findByStatusArrivingBetween(TurnStatus status, LocalDate from, LocalDate to);

    List<TurnEntity> findByStatusAtAirportArrivingBetween(TurnStatus status, String airportCode, LocalDate from, LocalDate to);

    void replaceFlightTurnsArrivingBetween(String airportCode, String flightNumber, LocalDateTime from, LocalDateTime to,
                                           List<TurnEntity> turns);
}
