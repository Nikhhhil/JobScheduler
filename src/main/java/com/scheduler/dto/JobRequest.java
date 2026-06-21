package com.scheduler.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JobRequest {

    @NotBlank(message = "Job name is required")
    private String name;

    @NotBlank(message = "Cron expression is required")
    private String cronExpr;

    @NotBlank(message = "Command is required")
    private String command;

    private Boolean enabled = true;
}
