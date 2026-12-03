package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.InvalidDateRangeException;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.TurnEntityMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnService;

import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.COMPLETED;

@Component
@RequiredArgsConstructor
public class FindEvaluatedTurnsCommand implements Command<AirportDateRangeParam, List<EvaluatedTurn>> {

    private final TurnService turnService;
    private final TurnEntityMapper turnEntityMapper;

    @Override
    public List<EvaluatedTurn> execute(final AirportDateRangeParam param) {
        requireChronological(param.getDateRange());
        return turnEntityMapper.toEvaluatedTurns(findCompletedTurns(param));
    }

    private void requireChronological(final DateRangeParam dateRange) {
        if (dateRange.getFrom().isAfter(dateRange.getTo())) {
            throw new InvalidDateRangeException(dateRange.getFrom(), dateRange.getTo());
        }
    }

    private List<TurnEntity> findCompletedTurns(final AirportDateRangeParam param) {
        final DateRangeParam dateRange = param.getDateRange();
        return param.getAirportCode() == null
                ? turnService.findByStatusArrivingBetween(COMPLETED, dateRange.getFrom(), dateRange.getTo())
                : turnService.findByStatusAtAirportArrivingBetween(COMPLETED, param.getAirportCode(), dateRange.getFrom(), dateRange.getTo());
    }
}
