package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api;

import org.mapstruct.InjectionStrategy;
import org.mapstruct.MapperConfig;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.MAPPER_IMPL_PACKAGE;

@MapperConfig(
        componentModel = MappingConstants.ComponentModel.SPRING,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        implementationPackage = MAPPER_IMPL_PACKAGE,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SharedMapperConfig {
}
