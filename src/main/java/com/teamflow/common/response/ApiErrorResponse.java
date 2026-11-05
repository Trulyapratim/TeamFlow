package com.teamflow.common.response;

import java.util.List;
import java.util.Map;

public record ApiErrorResponse(
        int status,
        String error,
        String message,
        Map<String, List<String>> fieldErrors
) {
}