package com.scheduler.executor;

public interface JobExecutor {

    ExecutionResult execute(String command);

    record ExecutionResult(boolean success, String errorMsg, long durationMs) {}
}
