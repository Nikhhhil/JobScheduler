package com.scheduler.service;

import com.scheduler.model.Job;
import com.scheduler.repository.JobRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Service
@Slf4j
public class SchedulerService implements Scheduler {

    private final TaskScheduler taskScheduler;
    private final JobRepository jobRepository;
    private final JobExecutionService jobExecutionService;

    private final ConcurrentHashMap<Long, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();

    public SchedulerService(TaskScheduler taskScheduler,
                            JobRepository jobRepository,
                            JobExecutionService jobExecutionService) {
        this.taskScheduler = taskScheduler;
        this.jobRepository = jobRepository;
        this.jobExecutionService = jobExecutionService;
    }

    @PostConstruct
    public void loadJobsOnStartup() {
        List<Job> enabledJobs = jobRepository.findByEnabledTrue();
        log.info("Loading {} enabled job(s) from database on startup", enabledJobs.size());
        enabledJobs.forEach(this::scheduleJob);
    }

    @Override
    public void scheduleJob(Job job) {
        ScheduledFuture<?> future = taskScheduler.schedule(
                () -> jobExecutionService.execute(job.getId()),
                new CronTrigger(job.getCronExpr())
        );
        scheduledTasks.put(job.getId(), future);
        log.info("Scheduled job [{}] with cron '{}'", job.getName(), job.getCronExpr());
    }

    @Override
    public void cancelJob(Long jobId) {
        ScheduledFuture<?> future = scheduledTasks.remove(jobId);
        if (future != null) {
            future.cancel(false);
            log.info("Cancelled scheduled task for job id={}", jobId);
        }
    }

    @Override
    public void rescheduleJob(Job job) {
        cancelJob(job.getId());
        if (Boolean.TRUE.equals(job.getEnabled())) {
            scheduleJob(job);
        }
    }

    public boolean isScheduled(Long jobId) {
        return scheduledTasks.containsKey(jobId);
    }
}
