package org.treilly.ejinterviewaircraftturnperformancebackend.dal.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus;

public interface TurnRepository {

    List<TurnEntity> findByStatusAndArrivalDateBetween(TurnStatus status, LocalDate from, LocalDate to);

    List<TurnEntity> findByStatusAndAirportCodeAndArrivalDateBetween(TurnStatus status, String airportCode, LocalDate from, LocalDate to);

    void replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween(String airportCode, String flightNumber,
                                                                     LocalDateTime from, LocalDateTime to, List<TurnEntity> turns);
}
