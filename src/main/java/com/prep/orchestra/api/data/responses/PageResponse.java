package com.prep.orchestra.api.data.responses;

import java.util.List;

public record PageResponse<T>(
    List<T> items,
    Long nextCursor
    )
{}
