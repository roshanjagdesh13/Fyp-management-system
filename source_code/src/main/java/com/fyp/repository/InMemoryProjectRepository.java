package com.fyp.repository;

import com.fyp.model.ProjectRecord;
import com.fyp.model.ProjectStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryProjectRepository implements ProjectRepository {
    private final Map<String, ProjectRecord> store = new LinkedHashMap<>();

    public InMemoryProjectRepository() {
    }

    @Override
    public ProjectRecord save(ProjectRecord record) {
        store.put(record.getProjectId(), copyOf(record));
        return copyOf(record);
    }

    @Override
    public Optional<ProjectRecord> findById(String projectId) {
        if (projectId == null) return Optional.empty();
        ProjectRecord found = store.get(projectId.trim());
        return found == null ? Optional.empty() : Optional.of(copyOf(found));
    }

    @Override
    public List<ProjectRecord> findAll() {
        List<ProjectRecord> list = new ArrayList<>();
        for (ProjectRecord r : store.values()) {
            list.add(copyOf(r));
        }
        return list;
    }

    @Override
    public boolean update(ProjectRecord record) {
        if (record == null || record.getProjectId() == null || !store.containsKey(record.getProjectId())) {
            return false;
        }
        store.put(record.getProjectId(), copyOf(record));
        return true;
    }

    @Override
    public boolean deleteById(String projectId) {
        if (projectId == null) return false;
        return store.remove(projectId.trim()) != null;
    }

    @Override
    public int countBySupervisor(String supervisorName) {
        if (supervisorName == null || supervisorName.isBlank()) return 0;
        int count = 0;
        for (ProjectRecord r : store.values()) {
            if (supervisorName.equalsIgnoreCase(r.getSupervisorName())
                    && r.getStatus() != ProjectStatus.REJECTED) {
                count++;
            }
        }
        return count;
    }

    private ProjectRecord copyOf(ProjectRecord r) {
        return new ProjectRecord(
                r.getProjectId(),
                r.getTitle(),
                r.getGroupName(),
                r.getGroupSize(),
                r.getSupervisorName(),
                r.getStatus(),
                r.getSubmissionDeadline(),
                r.getVersionNumber(),
                r.getLatestFileName(),
                r.getEvaluationMarks()
        );
    }
}
