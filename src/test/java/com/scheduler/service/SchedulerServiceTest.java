package com.scheduler.service;

import com.scheduler.model.Job;
import com.scheduler.model.Run;
import com.scheduler.repository.JobRepository;
import com.scheduler.repository.RunRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class SchedulerServiceTest {

    @Autowired
    private SchedulerService schedulerService;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private RunRepository runRepository;

    @BeforeEach
    void setUp() {
        runRepository.deleteAll();
        jobRepository.deleteAll();
    }

    @Test
    void executeJob_successfulCommand_recordsSuccessRun() {
        Job job = savedJob("echo hello");

        schedulerService.executeJob(job.getId());

        List<Run> runs = runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, 10));
        assertThat(runs).hasSize(1);
        Run run = runs.get(0);
        assertThat(run.getStatus()).isEqualTo(Run.RunStatus.SUCCESS);
        assertThat(run.getDurationMs()).isNotNegative();
        assertThat(run.getStartedAt()).isNotNull();
        assertThat(run.getFinishedAt()).isNotNull();
        assertThat(run.getErrorMsg()).isNull();
    }

    @Test
    void executeJob_failingCommand_recordsFailureRun() {
        Job job = savedJob("exit 1");

        schedulerService.executeJob(job.getId());

        List<Run> runs = runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, 10));
        assertThat(runs).hasSize(1);
        Run run = runs.get(0);
        assertThat(run.getStatus()).isEqualTo(Run.RunStatus.FAILURE);
        assertThat(run.getErrorMsg()).contains("exit");
        assertThat(run.getDurationMs()).isNotNegative();
    }

    @Test
    void executeJob_multipleRuns_orderedByStartedAtDesc() throws InterruptedException {
        Job job = savedJob("echo hello");

        schedulerService.executeJob(job.getId());
        Thread.sleep(10); // ensure distinct timestamps
        schedulerService.executeJob(job.getId());

        List<Run> runs = runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, 10));
        assertThat(runs).hasSize(2);
        assertThat(runs.get(0).getStartedAt()).isAfterOrEqualTo(runs.get(1).getStartedAt());
    }

    @Test
    void executeJob_disabledJob_doesNotRecordRun() {
        Job job = savedJob("echo hello");
        job.setEnabled(false);
        jobRepository.save(job);

        schedulerService.executeJob(job.getId());

        List<Run> runs = runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, 10));
        assertThat(runs).isEmpty();
    }

    @Test
    void executeJob_nonexistentJob_doesNotThrow() {
        // Should silently skip, not throw
        schedulerService.executeJob(99999L);
        assertThat(runRepository.count()).isZero();
    }

    private Job savedJob(String command) {
        Job job = new Job();
        job.setName("Test Job");
        job.setCronExpr("0 * * * * *");
        job.setCommand(command);
        job.setEnabled(true);
        return jobRepository.save(job);
    }
}
