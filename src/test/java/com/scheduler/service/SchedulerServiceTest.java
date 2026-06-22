package com.scheduler.service;

import com.scheduler.model.Job;
import com.scheduler.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockbean.MockBean;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;

@SpringBootTest
@ActiveProfiles("test")
class SchedulerServiceTest {

    @Autowired
    private SchedulerService schedulerService;

    @Autowired
    private JobRepository jobRepository;

    // Prevent real execution during scheduling tests
    @MockBean
    private JobExecutionService jobExecutionService;

    @BeforeEach
    void setUp() {
        jobRepository.deleteAll();
        doNothing().when(jobExecutionService).execute(any());
    }

    @Test
    void scheduleJob_registersTask() {
        Job job = savedJob();
        schedulerService.scheduleJob(job);

        assertThat(schedulerService.isScheduled(job.getId())).isTrue();
    }

    @Test
    void cancelJob_removesTask() {
        Job job = savedJob();
        schedulerService.scheduleJob(job);
        schedulerService.cancelJob(job.getId());

        assertThat(schedulerService.isScheduled(job.getId())).isFalse();
    }

    @Test
    void rescheduleJob_enabled_replacesTask() {
        Job job = savedJob();
        schedulerService.scheduleJob(job);
        job.setCronExpr("0 0 * * * *");
        schedulerService.rescheduleJob(job);

        assertThat(schedulerService.isScheduled(job.getId())).isTrue();
    }

    @Test
    void rescheduleJob_disabled_cancelsTask() {
        Job job = savedJob();
        schedulerService.scheduleJob(job);
        job.setEnabled(false);
        schedulerService.rescheduleJob(job);

        assertThat(schedulerService.isScheduled(job.getId())).isFalse();
    }

    private Job savedJob() {
        Job job = new Job();
        job.setName("Test Job");
        job.setCronExpr("0 * * * * *");
        job.setCommand("echo hello");
        job.setEnabled(true);
        return jobRepository.save(job);
    }
}
