package com.fyp.service;

import com.fyp.config.SystemConfig;
import com.fyp.model.ProjectRecord;
import com.fyp.model.ProjectStatus;
import com.fyp.model.Role;
import com.fyp.notification.NotificationSender;
import com.fyp.repository.ProjectRepository;
import com.fyp.security.AccessController;
import com.fyp.storage.FileStorage;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

public class ProjectService {
    private final ProjectRepository repository;
    private final FileStorage fileStorage;
    private final NotificationSender notificationSender;
    private final AccessController accessController;
    private final VersionManager versionManager;
    private final InputValidator validator;
    private final SystemConfig config;

    public ProjectService(
            ProjectRepository repository,
            FileStorage fileStorage,
            NotificationSender notificationSender,
            AccessController accessController,
            VersionManager versionManager,
            InputValidator validator,
            SystemConfig config
    ) {
        this.repository = repository;
        this.fileStorage = fileStorage;
        this.notificationSender = notificationSender;
        this.accessController = accessController;
        this.versionManager = versionManager;
        this.validator = validator;
        this.config = config;
    }

    public ProjectRecord createProject(
            Role actorRole,
            String projectId,
            String title,
            String groupName,
            int groupSize,
            String supervisorName,
            ProjectStatus status,
            String deadlineText,
            String deliverableFileName,
            String marksText
    ) {
        if (!accessController.canCreateOrEdit(actorRole)) {
            throw new SecurityException("You don't have permission to create projects.");
        }
        String cleanId = validator.requireNonBlank(projectId, "Project ID");
        if (repository.findById(cleanId).isPresent()) {
            throw new IllegalArgumentException("This project ID already exists.");
        }

        String cleanTitle = validator.requireNonBlank(title, "Project Title");
        String cleanGroup = validator.requireNonBlank(groupName, "Group Name");
        int validGroupSize = validator.validateGroupSize(groupSize);
        String cleanSupervisor = validator.requireNonBlank(supervisorName, "Supervisor Name");
        LocalDate deadline = validator.parseStrictDate(deadlineText, "Submission Deadline");
        Double marks = validator.validateOptionalMarks(marksText);

        if (marks != null && !canAssignMarks(actorRole)) {
            throw new SecurityException("You can't assign marks with your current role.");
        }

        ProjectStatus projectStatus = status == null ? ProjectStatus.SUBMITTED : status;
        if (projectStatus != ProjectStatus.REJECTED) {
            requireAvailableSupervisor(cleanSupervisor);
        }

        int version = versionManager.nextVersion(0);
        String versionedFile = versionManager.buildVersionedFileName(deliverableFileName, version);
        fileStorage.saveFile(cleanId, versionedFile, ("Deliverable for " + cleanId).getBytes(StandardCharsets.UTF_8));

        ProjectRecord record = new ProjectRecord(
                cleanId,
                cleanTitle,
                cleanGroup,
                validGroupSize,
                cleanSupervisor,
                projectStatus,
                deadline,
                version,
                versionedFile,
                marks
        );

        ProjectRecord saved = repository.save(record);
        notificationSender.sendNotification(cleanGroup, "Project " + cleanId + " created successfully.");
        return saved;
    }

    public boolean canAssignMarks(Role role) {
        return accessController.canAssignMarks(role);
    }

    public List<ProjectRecord> getAllProjects() {
        return repository.findAll();
    }

    public ProjectRecord getProjectById(String projectId) {
        String cleanId = validator.requireNonBlank(projectId, "Project ID");
        return repository.findById(cleanId)
                .orElseThrow(() -> new NoSuchElementException("Project not found."));
    }

    public ProjectRecord updateProject(
            Role actorRole,
            String projectId,
            String title,
            String groupName,
            int groupSize,
            String supervisorName,
            ProjectStatus status,
            String deadlineText,
            String deliverableFileName,
            String marksText
    ) {
        if (!accessController.canCreateOrEdit(actorRole)) {
            throw new SecurityException("You don't have permission to update projects.");
        }

        ProjectRecord existing = getProjectById(projectId);
        String cleanTitle = validator.requireNonBlank(title, "Project Title");
        String cleanGroup = validator.requireNonBlank(groupName, "Group Name");
        int validGroupSize = validator.validateGroupSize(groupSize);
        String cleanSupervisor = validator.requireNonBlank(supervisorName, "Supervisor Name");
        LocalDate deadline = validator.parseStrictDate(deadlineText, "Submission Deadline");
        Double marks = validator.validateOptionalMarks(marksText);

        if (marks != null && !canAssignMarks(actorRole)) {
            throw new SecurityException("You can't assign marks with your current role.");
        }

        ProjectStatus projectStatus = status == null ? existing.getStatus() : status;
        boolean alreadyCounted = existing.getStatus() != ProjectStatus.REJECTED
                && existing.getSupervisorName().equalsIgnoreCase(cleanSupervisor);
        if (projectStatus != ProjectStatus.REJECTED && !alreadyCounted) {
            requireAvailableSupervisor(cleanSupervisor);
        }

        int nextVer = versionManager.nextVersion(existing.getVersionNumber());
        String suppliedFile = deliverableFileName == null ? "" : deliverableFileName.trim();
        // Selecting a table row displays its current versioned filename in the form.
        // Treat that unchanged display value as reuse, not a new base filename.
        String chosenBaseFile = suppliedFile.isEmpty() || suppliedFile.equals(existing.getLatestFileName())
                ? versionManager.originalName(existing.getLatestFileName(), existing.getVersionNumber())
                : suppliedFile;
        String versionedFile = versionManager.buildVersionedFileName(chosenBaseFile, nextVer);
        fileStorage.saveFile(existing.getProjectId(), versionedFile, ("Updated v" + nextVer).getBytes(StandardCharsets.UTF_8));

        ProjectRecord updated = new ProjectRecord(
                existing.getProjectId(),
                cleanTitle,
                cleanGroup,
                validGroupSize,
                cleanSupervisor,
                projectStatus,
                deadline,
                nextVer,
                versionedFile,
                canAssignMarks(actorRole) ? marks : existing.getEvaluationMarks()
        );

        repository.update(updated);
        notificationSender.sendNotification(cleanGroup, "Project updated to v" + nextVer);
        return updated;
    }

    /** Change only evaluation marks, without revising the deliverable. */
    public ProjectRecord assignEvaluationMarks(Role actorRole, String projectId, String marksText) {
        if (!canAssignMarks(actorRole)) {
            throw new SecurityException("You can't assign marks with your current role.");
        }
        ProjectRecord existing = getProjectById(projectId);
        existing.setEvaluationMarks(validator.validateOptionalMarks(marksText));
        if (!repository.update(existing)) {
            throw new IllegalStateException("Could not update evaluation marks.");
        }
        notificationSender.sendNotification(existing.getGroupName(), "Evaluation marks updated for " + existing.getProjectId());
        return existing;
    }

    private void requireAvailableSupervisor(String supervisor) {
        if (repository.countBySupervisor(supervisor) >= config.getMaxSupervisionLoad()) {
            throw new IllegalStateException("This supervisor already has too many projects.");
        }
    }

    public void deleteProject(Role actorRole, String projectId) {
        if (!accessController.canDelete(actorRole)) {
            throw new SecurityException("Only coordinators can delete projects.");
        }
        ProjectRecord existing = getProjectById(projectId);
        boolean removed = repository.deleteById(existing.getProjectId());
        if (!removed) {
            throw new IllegalStateException("Could not delete project.");
        }
        notificationSender.sendNotification(existing.getGroupName(), "Project " + existing.getProjectId() + " deleted.");
    }
}
