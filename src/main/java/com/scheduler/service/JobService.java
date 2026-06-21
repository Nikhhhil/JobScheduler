package com.scheduler.service;

import com.scheduler.dto.JobRequest;
import com.scheduler.dto.JobResponse;
import com.scheduler.exception.JobNotFoundException;
import com.scheduler.model.Job;
import com.scheduler.repository.JobRepository;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.List;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final SchedulerService schedulerService;

    public JobService(JobRepository jobRepository, SchedulerService schedulerService) {
        this.jobRepository = jobRepository;
        this.schedulerService = schedulerService;
    }

    public JobResponse createJob(JobRequest request) {
        validateCron(request.getCronExpr());
        Job job = new Job();
        job.setName(request.getName());
        job.setCronExpr(request.getCronExpr());
        job.setCommand(request.getCommand());
        job.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);
        job = jobRepository.save(job);
        if (Boolean.TRUE.equals(job.getEnabled())) {
            schedulerService.scheduleJob(job);
        }
        return toResponse(job);
    }

    public List<JobResponse> getAllJobs() {
        return jobRepository.findAll().stream().map(this::toResponse).toList();
    }

    public JobResponse getJob(Long id) {
        return toResponse(findById(id));
    }

    public JobResponse updateJob(Long id, JobRequest request) {
        validateCron(request.getCronExpr());
        Job job = findById(id);
        job.setName(request.getName());
        job.setCronExpr(request.getCronExpr());
        job.setCommand(request.getCommand());
        if (request.getEnabled() != null) {
            job.setEnabled(request.getEnabled());
        }
        job = jobRepository.save(job);
        schedulerService.rescheduleJob(job);
        return toResponse(job);
    }

    public void deleteJob(Long id) {
        Job job = findById(id);
        schedulerService.cancelJob(id);
        jobRepository.delete(job);
    }

    private Job findById(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    private void validateCron(String expr) {
        try {
            CronExpression.parse(expr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid cron expression '" + expr + "': " + e.getMessage());
        }
    }

    private JobResponse toResponse(Job job) {
        JobResponse r = new JobResponse();
        r.setId(job.getId());
        r.setName(job.getName());
        r.setCronExpr(job.getCronExpr());
        r.setCommand(job.getCommand());
        r.setEnabled(job.getEnabled());
        r.setCreatedAt(job.getCreatedAt());
        r.setUpdatedAt(job.getUpdatedAt());
        try {
            ZonedDateTime next = CronExpression.parse(job.getCronExpr()).next(ZonedDateTime.now());
            r.setNextRunTime(next != null ? next.toLocalDateTime().toString() : null);
        } catch (Exception ignored) {
            r.setNextRunTime(null);
        }
        return r;
    }
}
