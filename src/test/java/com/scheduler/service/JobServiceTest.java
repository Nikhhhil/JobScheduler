package com.scheduler.service;

import com.scheduler.dto.JobRequest;
import com.scheduler.dto.JobResponse;
import com.scheduler.exception.JobNotFoundException;
import com.scheduler.model.Job;
import com.scheduler.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockbean.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doNothing;

@SpringBootTest
@ActiveProfiles("test")
class JobServiceTest {

    @Autowired
    private JobService jobService;

    @Autowired
    private JobRepository jobRepository;

    @MockBean
    private SchedulerService schedulerService;

    @BeforeEach
    void setUp() {
        jobRepository.deleteAll();
        doNothing().when(schedulerService).scheduleJob(org.mockito.ArgumentMatchers.any());
        doNothing().when(schedulerService).cancelJob(org.mockito.ArgumentMatchers.any());
        doNothing().when(schedulerService).rescheduleJob(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void createJob_savesAndReturnsResponse() {
        JobResponse response = jobService.createJob(buildRequest("0 * * * * *"));

        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Test Job");
        assertThat(response.getCronExpr()).isEqualTo("0 * * * * *");
        assertThat(response.getEnabled()).isTrue();
        assertThat(response.getNextRunTime()).isNotNull();
    }

    @Test
    void createJob_invalidCron_throwsIllegalArgument() {
        JobRequest request = buildRequest("invalid-cron");
        assertThatThrownBy(() -> jobService.createJob(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid cron expression");
    }

    @Test
    void getAllJobs_returnsAllSaved() {
        jobService.createJob(buildRequest("0 * * * * *"));
        jobService.createJob(buildRequest("0 0 * * * *"));

        List<JobResponse> jobs = jobService.getAllJobs();
        assertThat(jobs).hasSize(2);
    }

    @Test
    void getJob_notFound_throwsJobNotFoundException() {
        assertThatThrownBy(() -> jobService.getJob(999L))
                .isInstanceOf(JobNotFoundException.class);
    }

    @Test
    void updateJob_changesFieldsAndReschedules() {
        JobResponse created = jobService.createJob(buildRequest("0 * * * * *"));

        JobRequest update = buildRequest("0 0 * * * *");
        update.setName("Updated Job");
        JobResponse updated = jobService.updateJob(created.getId(), update);

        assertThat(updated.getName()).isEqualTo("Updated Job");
        assertThat(updated.getCronExpr()).isEqualTo("0 0 * * * *");
    }

    @Test
    void deleteJob_removesFromDb() {
        JobResponse created = jobService.createJob(buildRequest("0 * * * * *"));
        jobService.deleteJob(created.getId());

        assertThat(jobRepository.findById(created.getId())).isEmpty();
    }

    @Test
    void deleteJob_notFound_throwsJobNotFoundException() {
        assertThatThrownBy(() -> jobService.deleteJob(999L))
                .isInstanceOf(JobNotFoundException.class);
    }

    private JobRequest buildRequest(String cronExpr) {
        JobRequest request = new JobRequest();
        request.setName("Test Job");
        request.setCronExpr(cronExpr);
        request.setCommand("echo hello");
        request.setEnabled(true);
        return request;
    }
}
