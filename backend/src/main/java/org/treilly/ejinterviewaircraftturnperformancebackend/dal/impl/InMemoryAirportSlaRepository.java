package org.treilly.ejinterviewaircraftturnperformancebackend.dal.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;

@Repository
public class InMemoryAirportSlaRepository implements AirportSlaRepository {

    private final Map<String, AirportSlaEntity> rowsByAirportCode = new LinkedHashMap<>();

    @Override
    public synchronized List<AirportSlaEntity> findAll() {
        return List.copyOf(rowsByAirportCode.values());
    }

    @Override
    public synchronized Optional<AirportSlaEntity> findByAirportCode(final String airportCode) {
        return Optional.ofNullable(rowsByAirportCode.get(airportCode));
    }

    @Override
    public synchronized void saveAll(final List<AirportSlaEntity> airportSlas) {
        airportSlas.forEach(row -> rowsByAirportCode.put(row.getAirportCode(), row));
    }
}
