package org.treilly.ejinterviewaircraftturnperformancebackend.model.service;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum EventType {
    @JsonProperty("aircraftArrival") AIRCRAFT_ARRIVAL,
    @JsonProperty("aircraftUnloading") AIRCRAFT_UNLOADING,
    @JsonProperty("aircraftCleaning") AIRCRAFT_CLEANING,
    @JsonProperty("aircraftLoading") AIRCRAFT_LOADING,
    @JsonProperty("departurePreparation") DEPARTURE_PREPARATION,
    @JsonProperty("aircraftDeparture") AIRCRAFT_DEPARTURE
}
