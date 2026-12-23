package com.prep.orchestra.api.workers;

import java.util.List;

public record ShutdownResult(
        boolean isTerminated,
        List<Runnable> notStarted
) {
    public ShutdownResult {
        notStarted = List.copyOf(notStarted);
    }
}
