package com.scheduler.repository;

import com.scheduler.model.Job;
import com.scheduler.model.Run;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RunRepository extends JpaRepository<Run, Long> {
    List<Run> findByJobOrderByStartedAtDesc(Job job, Pageable pageable);
    Page<Run> findAllByOrderByStartedAtDesc(Pageable pageable);
}
