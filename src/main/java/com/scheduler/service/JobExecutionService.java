package com.scheduler.service;

import com.scheduler.executor.JobExecutor;
import com.scheduler.model.Job;
import com.scheduler.model.Run;
import com.scheduler.repository.JobRepository;
import com.scheduler.repository.RunRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
public class JobExecutionService {

    private final JobRepository jobRepository;
    private final RunRepository runRepository;
    private final JobExecutor jobExecutor;

    public JobExecutionService(JobRepository jobRepository,
                               RunRepository runRepository,
                               JobExecutor jobExecutor) {
        this.jobRepository = jobRepository;
        this.runRepository = runRepository;
        this.jobExecutor = jobExecutor;
    }

    public void execute(Long jobId) {
        Job job = jobRepository.findById(jobId).orElse(null);
        if (job == null || !Boolean.TRUE.equals(job.getEnabled())) {
            log.warn("Job id={} not found or disabled, skipping execution", jobId);
            return;
        }

        log.info("Executing job [{}]: {}", job.getName(), job.getCommand());

        JobExecutor.ExecutionResult result = jobExecutor.execute(job.getCommand());

        Run run = new Run();
        run.setJob(job);
        run.setStartedAt(LocalDateTime.now().minusNanos(result.durationMs() * 1_000_000L));
        run.setFinishedAt(LocalDateTime.now());
        run.setDurationMs(result.durationMs());
        run.setStatus(result.success() ? Run.RunStatus.SUCCESS : Run.RunStatus.FAILURE);
        run.setErrorMsg(result.errorMsg());

        runRepository.save(run);
        log.info("Job [{}] finished — status={}, duration={}ms", job.getName(), run.getStatus(), run.getDurationMs());
    }
}
