package org.treilly.ejinterviewaircraftturnperformancebackend.service.api;

import java.util.List;
import java.util.Optional;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;

public interface AirportSlaService {

    List<AirportSlaEntity> findAll();

    Optional<AirportSlaEntity> findByAirportCode(String airportCode);

    void saveAll(List<AirportSlaEntity> airportSlas);
}
