package com.prep.orchestra.api.data.contracts;

import com.prep.orchestra.api.data.enums.JobStatus;
import com.prep.orchestra.api.data.enums.JobType;
import jakarta.validation.constraints.NotNull;

public record JobRequest (
        @NotNull
        JobType jobType,

        @NotNull
        JobStatus jobStatus
) {

}
