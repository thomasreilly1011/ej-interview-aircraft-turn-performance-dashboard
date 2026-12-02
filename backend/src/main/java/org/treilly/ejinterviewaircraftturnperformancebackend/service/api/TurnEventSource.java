package org.treilly.ejinterviewaircraftturnperformancebackend.service.api;

import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.TurnEvent;

public interface TurnEventSource {

    List<TurnEvent> fetchEvents();
}
