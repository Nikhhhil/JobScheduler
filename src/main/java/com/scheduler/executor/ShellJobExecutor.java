package com.scheduler.executor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class ShellJobExecutor implements JobExecutor {

    private static final int TIMEOUT_SECONDS = 30;

    @Override
    public ExecutionResult execute(String command) {
        long startMs = System.currentTimeMillis();
        try {
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", command);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            long durationMs = System.currentTimeMillis() - startMs;

            if (!finished) {
                process.destroyForcibly();
                return new ExecutionResult(false, "Timed out after " + TIMEOUT_SECONDS + " seconds", durationMs);
            }
            if (process.exitValue() == 0) {
                return new ExecutionResult(true, null, durationMs);
            }
            return new ExecutionResult(false, "Process exited with code: " + process.exitValue(), durationMs);

        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - startMs;
            log.error("Shell execution failed for command '{}': {}", command, e.getMessage());
            return new ExecutionResult(false, e.getMessage(), durationMs);
        }
    }
}
