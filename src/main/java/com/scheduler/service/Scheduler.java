package com.scheduler.service;

import com.scheduler.model.Job;

public interface Scheduler {
    void scheduleJob(Job job);
    void cancelJob(Long jobId);
    void rescheduleJob(Job job);
}
