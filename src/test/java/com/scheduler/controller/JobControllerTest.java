package com.scheduler.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scheduler.dto.JobRequest;
import com.scheduler.dto.JobResponse;
import com.scheduler.dto.RunResponse;
import com.scheduler.exception.JobNotFoundException;
import com.scheduler.service.JobService;
import com.scheduler.service.RunService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockbean.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(JobController.class)
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JobService jobService;

    @MockBean
    private RunService runService;

    @Test
    void createJob_validRequest_returns201() throws Exception {
        JobRequest request = buildRequest("0 * * * * *");
        JobResponse response = buildJobResponse(1L, "0 * * * * *");
        when(jobService.createJob(any())).thenReturn(response);

        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Job"))
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void createJob_missingName_returns400() throws Exception {
        JobRequest request = new JobRequest();
        request.setCronExpr("0 * * * * *");
        request.setCommand("echo hello");

        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createJob_invalidCron_returns400() throws Exception {
        JobRequest request = buildRequest("bad-cron");
        when(jobService.createJob(any()))
                .thenThrow(new IllegalArgumentException("Invalid cron expression 'bad-cron'"));

        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Invalid cron")));
    }

    @Test
    void getAllJobs_returnsListOf200() throws Exception {
        when(jobService.getAllJobs()).thenReturn(List.of(
                buildJobResponse(1L, "0 * * * * *"),
                buildJobResponse(2L, "0 0 * * * *")
        ));

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getJob_existingId_returns200() throws Exception {
        when(jobService.getJob(1L)).thenReturn(buildJobResponse(1L, "0 * * * * *"));

        mockMvc.perform(get("/api/jobs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getJob_notFound_returns404() throws Exception {
        when(jobService.getJob(99L)).thenThrow(new JobNotFoundException(99L));

        mockMvc.perform(get("/api/jobs/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateJob_validRequest_returns200() throws Exception {
        JobRequest request = buildRequest("0 0 * * * *");
        JobResponse response = buildJobResponse(1L, "0 0 * * * *");
        when(jobService.updateJob(eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/api/jobs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cronExpr").value("0 0 * * * *"));
    }

    @Test
    void deleteJob_existingId_returns204() throws Exception {
        doNothing().when(jobService).deleteJob(1L);

        mockMvc.perform(delete("/api/jobs/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteJob_notFound_returns404() throws Exception {
        doThrow(new JobNotFoundException(99L)).when(jobService).deleteJob(99L);

        mockMvc.perform(delete("/api/jobs/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getJobRuns_returnsRunList() throws Exception {
        RunResponse run = new RunResponse();
        run.setId(1L);
        run.setJobId(1L);
        run.setStatus("SUCCESS");
        run.setDurationMs(42L);
        run.setStartedAt(LocalDateTime.now());
        when(runService.getRunsForJob(eq(1L), anyInt())).thenReturn(List.of(run));

        mockMvc.perform(get("/api/jobs/1/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));
    }

    private JobRequest buildRequest(String cronExpr) {
        JobRequest r = new JobRequest();
        r.setName("Test Job");
        r.setCronExpr(cronExpr);
        r.setCommand("echo hello");
        r.setEnabled(true);
        return r;
    }

    private JobResponse buildJobResponse(Long id, String cronExpr) {
        JobResponse r = new JobResponse();
        r.setId(id);
        r.setName("Test Job");
        r.setCronExpr(cronExpr);
        r.setCommand("echo hello");
        r.setEnabled(true);
        r.setCreatedAt(LocalDateTime.now());
        r.setUpdatedAt(LocalDateTime.now());
        return r;
    }
}
