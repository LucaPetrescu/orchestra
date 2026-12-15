package com.prep.orchestra.api.workers;

import java.util.concurrent.ThreadPoolExecutor;

public class JobExecutor {

    private final ThreadPoolExecutor executor;

    public JobExecutor() {
        this.executor = new ThreadPoolExecutor();
    }

}
