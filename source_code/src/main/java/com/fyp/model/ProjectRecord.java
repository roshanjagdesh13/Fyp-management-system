package com.fyp.model;

import java.time.LocalDate;
import java.util.Objects;

public class ProjectRecord {
    private String projectId;
    private String title;
    private String groupName;
    private int groupSize;
    private String supervisorName;
    private ProjectStatus status;
    private LocalDate submissionDeadline;
    private int versionNumber;
    private String latestFileName;
    private Double evaluationMarks;

    public ProjectRecord(
            String projectId,
            String title,
            String groupName,
            int groupSize,
            String supervisorName,
            ProjectStatus status,
            LocalDate submissionDeadline,
            int versionNumber,
            String latestFileName,
            Double evaluationMarks
    ) {
        this.projectId = projectId;
        this.title = title;
        this.groupName = groupName;
        this.groupSize = groupSize;
        this.supervisorName = supervisorName;
        this.status = status;
        this.submissionDeadline = submissionDeadline;
        this.versionNumber = versionNumber;
        this.latestFileName = latestFileName;
        this.evaluationMarks = evaluationMarks;
    }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public int getGroupSize() { return groupSize; }
    public void setGroupSize(int groupSize) { this.groupSize = groupSize; }
    public String getSupervisorName() { return supervisorName; }
    public void setSupervisorName(String supervisorName) { this.supervisorName = supervisorName; }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }
    public LocalDate getSubmissionDeadline() { return submissionDeadline; }
    public void setSubmissionDeadline(LocalDate submissionDeadline) { this.submissionDeadline = submissionDeadline; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
    public String getLatestFileName() { return latestFileName; }
    public void setLatestFileName(String latestFileName) { this.latestFileName = latestFileName; }
    public Double getEvaluationMarks() { return evaluationMarks; }
    public void setEvaluationMarks(Double evaluationMarks) { this.evaluationMarks = evaluationMarks; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProjectRecord that)) return false;
        return Objects.equals(projectId, that.projectId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(projectId);
    }
}
