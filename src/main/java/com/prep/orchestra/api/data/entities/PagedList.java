package com.prep.orchestra.api.data.entities;

import java.util.List;

public record PagedList<T>(List<T> items, int page, boolean hasNext) {}
