package com.scheduler.service;

import com.scheduler.model.Job;
import com.scheduler.model.Run;
import com.scheduler.repository.JobRepository;
import com.scheduler.repository.RunRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockbean.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doNothing;

@SpringBootTest
@ActiveProfiles("test")
class JobExecutionServiceTest {

    @Autowired
    private JobExecutionService jobExecutionService;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private RunRepository runRepository;

    // Prevent @PostConstruct in SchedulerService from scheduling jobs during these tests
    @MockBean
    private SchedulerService schedulerService;

    @BeforeEach
    void setUp() {
        runRepository.deleteAll();
        jobRepository.deleteAll();
        doNothing().when(schedulerService).scheduleJob(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void execute_successfulCommand_recordsSuccessRun() {
        Job job = savedJob("echo hello");

        jobExecutionService.execute(job.getId());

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
    void execute_failingCommand_recordsFailureRun() {
        Job job = savedJob("exit 1");

        jobExecutionService.execute(job.getId());

        List<Run> runs = runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, 10));
        assertThat(runs).hasSize(1);
        Run run = runs.get(0);
        assertThat(run.getStatus()).isEqualTo(Run.RunStatus.FAILURE);
        assertThat(run.getErrorMsg()).isNotBlank();
        assertThat(run.getDurationMs()).isNotNegative();
    }

    @Test
    void execute_multipleRuns_orderedByStartedAtDesc() throws InterruptedException {
        Job job = savedJob("echo hello");

        jobExecutionService.execute(job.getId());
        Thread.sleep(10);
        jobExecutionService.execute(job.getId());

        List<Run> runs = runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, 10));
        assertThat(runs).hasSize(2);
        assertThat(runs.get(0).getFinishedAt()).isAfterOrEqualTo(runs.get(1).getFinishedAt());
    }

    @Test
    void execute_disabledJob_doesNotRecordRun() {
        Job job = savedJob("echo hello");
        job.setEnabled(false);
        jobRepository.save(job);

        jobExecutionService.execute(job.getId());

        List<Run> runs = runRepository.findByJobOrderByStartedAtDesc(job, PageRequest.of(0, 10));
        assertThat(runs).isEmpty();
    }

    @Test
    void execute_nonexistentJob_doesNotThrow() {
        jobExecutionService.execute(99999L);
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
