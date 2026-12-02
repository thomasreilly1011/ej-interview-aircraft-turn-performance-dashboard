package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api;

import java.util.List;
import org.mapstruct.Mapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSlaResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;

@Mapper(config = SharedMapperConfig.class)
public interface AirportSlaResponseMapper {

    AirportSlaResponse toResponse(AirportSlaEntity airportSla);

    List<AirportSlaResponse> toResponses(List<AirportSlaEntity> airportSlas);
}
