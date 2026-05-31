package com.kosmoskan.repository;

import com.kosmoskan.entity.Work;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkRepository extends JpaRepository<Work, Long> {
    List<Work> findByStudentNameContainingIgnoreCase(String studentName);
    List<Work> findByStatus(Work.WorkStatus status);
}
