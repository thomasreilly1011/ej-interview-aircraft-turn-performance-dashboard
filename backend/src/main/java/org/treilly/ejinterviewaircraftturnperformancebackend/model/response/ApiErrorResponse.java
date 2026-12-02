package org.treilly.ejinterviewaircraftturnperformancebackend.model.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@JsonPropertyOrder({"status", "error", "message", "path"})
public class ApiErrorResponse {

    int status;
    String error;
    String message;
    String path;
}
