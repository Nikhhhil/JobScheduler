package com.scheduler.service;

import com.scheduler.dto.RunResponse;
import com.scheduler.exception.JobNotFoundException;
import com.scheduler.model.Job;
import com.scheduler.model.Run;
import com.scheduler.repository.JobRepository;
import com.scheduler.repository.RunRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RunService {

    private final RunRepository runRepository;
    private final JobRepository jobRepository;

    public RunService(RunRepository runRepository, JobRepository jobRepository) {
        this.runRepository = runRepository;
        this.jobRepository = jobRepository;
    }

    public List<RunResponse> getRunsForJob(Long jobId, int limit) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));
        return runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, limit))
                .stream().map(this::toResponse).toList();
    }

    public Page<RunResponse> getAllRuns(Pageable pageable) {
        return runRepository.findAllByOrderByStartedAtDesc(pageable)
                .map(this::toResponse);
    }

    private RunResponse toResponse(Run run) {
        RunResponse r = new RunResponse();
        r.setId(run.getId());
        r.setJobId(run.getJob().getId());
        r.setJobName(run.getJob().getName());
        r.setStatus(run.getStatus().name());
        r.setStartedAt(run.getStartedAt());
        r.setFinishedAt(run.getFinishedAt());
        r.setDurationMs(run.getDurationMs());
        r.setErrorMsg(run.getErrorMsg());
        return r;
    }
}
