package com.scheduler.service;

import com.scheduler.model.Job;
import com.scheduler.model.Run;
import com.scheduler.repository.JobRepository;
import com.scheduler.repository.RunRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class SchedulerService {

    private final TaskScheduler taskScheduler;
    private final JobRepository jobRepository;
    private final RunRepository runRepository;

    private final ConcurrentHashMap<Long, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();

    public SchedulerService(TaskScheduler taskScheduler,
                            JobRepository jobRepository,
                            RunRepository runRepository) {
        this.taskScheduler = taskScheduler;
        this.jobRepository = jobRepository;
        this.runRepository = runRepository;
    }

    @PostConstruct
    public void loadJobsOnStartup() {
        List<Job> enabledJobs = jobRepository.findByEnabledTrue();
        log.info("Loading {} enabled job(s) from database on startup", enabledJobs.size());
        enabledJobs.forEach(this::scheduleJob);
    }

    public void scheduleJob(Job job) {
        ScheduledFuture<?> future = taskScheduler.schedule(
                () -> executeJob(job.getId()),
                new CronTrigger(job.getCronExpr())
        );
        scheduledTasks.put(job.getId(), future);
        log.info("Scheduled job [{}] with cron '{}'", job.getName(), job.getCronExpr());
    }

    public void cancelJob(Long jobId) {
        ScheduledFuture<?> future = scheduledTasks.remove(jobId);
        if (future != null) {
            future.cancel(false);
            log.info("Cancelled scheduled task for job id={}", jobId);
        }
    }

    public void rescheduleJob(Job job) {
        cancelJob(job.getId());
        if (Boolean.TRUE.equals(job.getEnabled())) {
            scheduleJob(job);
        }
    }

    public void executeJob(Long jobId) {
        Job job = jobRepository.findById(jobId).orElse(null);
        if (job == null || !Boolean.TRUE.equals(job.getEnabled())) {
            log.warn("Job id={} not found or disabled, skipping execution", jobId);
            return;
        }

        log.info("Executing job [{}]: {}", job.getName(), job.getCommand());

        Run run = new Run();
        run.setJob(job);
        run.setStartedAt(LocalDateTime.now());

        long startMs = System.currentTimeMillis();

        try {
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", job.getCommand());
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(30, TimeUnit.SECONDS);

            long durationMs = System.currentTimeMillis() - startMs;
            run.setFinishedAt(LocalDateTime.now());
            run.setDurationMs(durationMs);

            if (!finished) {
                process.destroyForcibly();
                run.setStatus(Run.RunStatus.FAILURE);
                run.setErrorMsg("Job timed out after 30 seconds");
            } else if (process.exitValue() == 0) {
                run.setStatus(Run.RunStatus.SUCCESS);
            } else {
                run.setStatus(Run.RunStatus.FAILURE);
                run.setErrorMsg("Process exited with code: " + process.exitValue());
            }
        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - startMs;
            run.setFinishedAt(LocalDateTime.now());
            run.setDurationMs(durationMs);
            run.setStatus(Run.RunStatus.FAILURE);
            run.setErrorMsg(e.getMessage());
            log.error("Job [{}] threw exception: {}", job.getName(), e.getMessage());
        }

        runRepository.save(run);
        log.info("Job [{}] finished — status={}, duration={}ms", job.getName(), run.getStatus(), run.getDurationMs());
    }
}
