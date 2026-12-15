package com.prep.orchestra.api.data.contracts;

import java.util.List;

public record PageResponse<T>(
    List<T> items,
    String nextCursor
    )
{}
