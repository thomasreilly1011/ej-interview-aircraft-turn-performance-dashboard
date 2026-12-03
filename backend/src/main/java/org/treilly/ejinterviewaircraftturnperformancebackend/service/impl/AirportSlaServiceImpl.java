package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.AirportSlaService;

@Service
@RequiredArgsConstructor
public class AirportSlaServiceImpl extends DataStoreService implements AirportSlaService {

    private static final String FIND_ALL = "find all airport SLAs";
    private static final String FIND_BY_AIRPORT = "find airport SLA by airport code";
    private static final String SAVE_ALL = "save airport SLAs";

    private final AirportSlaRepository airportSlaRepository;

    @Override
    public List<AirportSlaEntity> findAll() {
        return query(FIND_ALL, airportSlaRepository::findAll);
    }

    @Override
    public Optional<AirportSlaEntity> findByAirportCode(final String airportCode) {
        return query(FIND_BY_AIRPORT, () -> airportSlaRepository.findByAirportCode(airportCode));
    }

    @Override
    public void saveAll(final List<AirportSlaEntity> airportSlas) {
        command(SAVE_ALL, () -> airportSlaRepository.saveAll(airportSlas));
    }
}
