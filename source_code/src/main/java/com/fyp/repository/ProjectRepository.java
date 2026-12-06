package com.fyp.repository;

import com.fyp.model.ProjectRecord;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository {
    ProjectRecord save(ProjectRecord record);
    Optional<ProjectRecord> findById(String projectId);
    List<ProjectRecord> findAll();
    boolean update(ProjectRecord record);
    boolean deleteById(String projectId);
    int countBySupervisor(String supervisorName);
}
