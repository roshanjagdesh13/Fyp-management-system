package com.fyp;

import com.fyp.config.SystemConfig;
import com.fyp.model.ProjectRecord;
import com.fyp.model.ProjectStatus;
import com.fyp.model.Role;
import com.fyp.notification.InAppNotificationSender;
import com.fyp.repository.InMemoryProjectRepository;
import com.fyp.security.AccessController;
import com.fyp.service.InputValidator;
import com.fyp.service.ProjectService;
import com.fyp.service.VersionManager;
import com.fyp.storage.LocalFileStorage;

public class CrudAndValidationSmokeTest {
    public static void main(String[] args) {
        SystemConfig config = new SystemConfig();
        InMemoryProjectRepository repo = new InMemoryProjectRepository();
        LocalFileStorage storage = new LocalFileStorage();
        InAppNotificationSender notifier = new InAppNotificationSender();
        ProjectService service = new ProjectService(
                repo,
                storage,
                notifier,
                new AccessController(),
                new VersionManager(),
                new InputValidator(config),
                config
        );

        InputValidator validator = new InputValidator(config);
        assert validator.validateOptionalMarks(" ") == null;
        assert validator.validateOptionalMarks("0") == 0.0;
        assert validator.validateOptionalMarks("100") == 100.0;
        for (String invalidMark : new String[]{"NaN", "Infinity", "-0.1", "100.1"}) {
            try {
                validator.validateOptionalMarks(invalidMark);
                throw new AssertionError("Accepted invalid mark: " + invalidMark);
            } catch (IllegalArgumentException expected) {
                // Finite marks in the configured range are required.
            }
        }
        assert validator.parseStrictDate("15 December 2026", "deadline")
                .equals(java.time.LocalDate.of(2026, 12, 15));

        ProjectRecord created = service.createProject(
                Role.COORDINATOR,
                "FYP-999",
                "Blockchain Audit System",
                "TeamA",
                3,
                "Dr. Sana",
                ProjectStatus.SUBMITTED,
                "2026-12-25",
                "proposal.pdf",
                null
        );
        assert "FYP-999".equals(created.getProjectId());
        assert service.getProjectById("FYP-999").getVersionNumber() == 1;

        ProjectRecord updated = service.updateProject(
                Role.COORDINATOR,
                "FYP-999",
                "Blockchain Audit System v2",
                "TeamA",
                3,
                "Dr. Sana",
                ProjectStatus.APPROVED,
                "2026-12-26",
                "proposal.pdf",
                "91.0"
        );
        assert updated.getVersionNumber() == 2;

        ProjectRecord reused = service.updateProject(
                Role.COORDINATOR, "FYP-999", "Revised proposal", "TeamA", 3,
                "Dr. Sana", ProjectStatus.APPROVED, "2026-12-26", null, "91.0"
        );
        assert reused.getVersionNumber() == 3;
        assert "proposal_v3.pdf".equals(reused.getLatestFileName());
        VersionManager versions = new VersionManager();
        assert "report.v2".equals(versions.originalName("report_v3.v2", 3));
        assert "README".equals(versions.originalName("README_v2", 2));
        assert "already_named_v7.pdf".equals(versions.originalName("already_named_v7.pdf", 2));

        ProjectRecord studentEdit = service.updateProject(
                Role.STUDENT, "FYP-999", "Proposal with updated title", "TeamA", 3,
                "Dr. Sana", ProjectStatus.APPROVED, "2026-12-26", null, null
        );
        assert "Proposal with updated title".equals(studentEdit.getTitle());
        assert studentEdit.getEvaluationMarks() == 91.0;
        assert service.getProjectById("FYP-999").getEvaluationMarks() == 91.0;

        ProjectRecord coordinatorEdit = service.updateProject(
                Role.COORDINATOR, "FYP-999", "Proposal with updated title", "TeamA", 3,
                "Dr. Sana", ProjectStatus.APPROVED, "2026-12-26", null, ""
        );
        assert coordinatorEdit.getEvaluationMarks() == null;

        boolean dateValidationWorks = false;
        try {
            service.createProject(
                    Role.COORDINATOR,
                    "FYP-TEST",
                    "Test Project",
                    "TestGroup",
                    2,
                    "Dr. Ali",
                    ProjectStatus.SUBMITTED,
                    "45 February 2026",
                    "doc.pdf",
                    null
            );
        } catch (IllegalArgumentException expected) {
            dateValidationWorks = true;
        }
        assert dateValidationWorks : "Date validation failed";

        service.deleteProject(Role.COORDINATOR, "FYP-999");
        assert repo.findById("FYP-999").isEmpty();

        verifySupervisorCapacity();
        verifyDisplayedFileReuse();
        verifyStorageCopies();
        verifyIndependentEvaluation();
        verifyPermissionAndValidationBoundaries();
        System.out.println("All tests passed.");
    }
    private static void verifyPermissionAndValidationBoundaries() {
        SystemConfig config = new SystemConfig();
        InMemoryProjectRepository repository = new InMemoryProjectRepository();
        InAppNotificationSender notifier = new InAppNotificationSender();
        ProjectService service = new ProjectService(repository, new LocalFileStorage(), notifier,
                new AccessController(), new VersionManager(), new InputValidator(config), config);
        ProjectRecord created = service.createProject(Role.STUDENT, "BOUND-1", "Report", "Team", 2,
                "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", "report.pdf", null);
        int before = notifier.getDeliveryLog().size();
        for (int size : new int[]{1, 5}) {
            try {
                service.createProject(Role.STUDENT, "BAD-" + size, "Report", "Team", size,
                        "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", null, null);
                throw new AssertionError("Invalid group size accepted");
            } catch (IllegalArgumentException expected) { }
        }
        try {
            service.createProject(Role.SUPERVISOR, " BOUND-1 ", "Duplicate", "Team", 4,
                    "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", null, null);
            throw new AssertionError("Duplicate project accepted");
        } catch (IllegalArgumentException expected) { }
        try {
            service.createProject(Role.EVALUATOR, "EVAL-CREATE", "Unauthorized", "Team", 4,
                    "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", null, null);
            throw new AssertionError("Evaluator created project");
        } catch (SecurityException expected) { }
        for (Role role : new Role[]{Role.STUDENT, Role.SUPERVISOR, Role.EVALUATOR, null}) {
            try {
                service.deleteProject(role, "BOUND-1");
                throw new AssertionError("Unauthorized deletion accepted");
            } catch (SecurityException expected) { }
        }
        assert service.getAllProjects().size() == 1 && notifier.getDeliveryLog().size() == before;
        assert service.getProjectById("BOUND-1").getTitle().equals(created.getTitle());
        assert service.getProjectById("BOUND-1").getVersionNumber() == 1;
        ProjectRecord upper = service.createProject(Role.SUPERVISOR, "BOUND-2", "Report", "Team", 4,
                "Dr. Ali", ProjectStatus.DRAFT, "2026-12-25", null, null);
        assert upper.getGroupSize() == 4;
        service.deleteProject(Role.COORDINATOR, "BOUND-1");
        assert repository.findById("BOUND-1").isEmpty() && repository.findById("BOUND-2").isPresent();
        assert new InMemoryProjectRepository().findAll().isEmpty(); // Scope is a single application session.
    }

    private static void verifyIndependentEvaluation() {
        SystemConfig config = new SystemConfig();
        InMemoryProjectRepository repository = new InMemoryProjectRepository();
        InAppNotificationSender notifier = new InAppNotificationSender();
        LocalFileStorage storage = new LocalFileStorage();
        ProjectService service = new ProjectService(repository, storage, notifier, new AccessController(),
                new VersionManager(), new InputValidator(config), config);
        ProjectRecord original = service.createProject(Role.COORDINATOR, "EVAL-1", "Report", "Team", 2,
                "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", "proposal.pdf", null);
        for (Role role : new Role[]{Role.EVALUATOR, Role.SUPERVISOR, Role.COORDINATOR}) {
            ProjectRecord rated = service.assignEvaluationMarks(role, " EVAL-1 ", "89.5");
            assert rated.getEvaluationMarks() == 89.5;
            assert rated.getVersionNumber() == original.getVersionNumber();
            assert rated.getLatestFileName().equals(original.getLatestFileName());
            assert rated.getTitle().equals(original.getTitle());
            assert rated.getStatus() == original.getStatus();
            assert service.getProjectById("EVAL-1").getEvaluationMarks() == 89.5;
        }
        int logSize = notifier.getDeliveryLog().size();
        for (Role role : new Role[]{Role.STUDENT, null}) {
            try {
                service.assignEvaluationMarks(role, "EVAL-1", "0");
                throw new AssertionError("Unauthorized evaluation accepted");
            } catch (SecurityException expected) {
                assert service.getProjectById("EVAL-1").getEvaluationMarks() == 89.5;
            }
        }
        for (String invalid : new String[]{"NaN", "Infinity", "101", "-1"}) {
            try {
                service.assignEvaluationMarks(Role.EVALUATOR, "EVAL-1", invalid);
                throw new AssertionError("Invalid marks accepted");
            } catch (IllegalArgumentException expected) {
                assert service.getProjectById("EVAL-1").getEvaluationMarks() == 89.5;
            }
        }
        assert notifier.getDeliveryLog().size() == logSize;
        assert service.assignEvaluationMarks(Role.EVALUATOR, "EVAL-1", "0").getEvaluationMarks() == 0.0;
        assert service.assignEvaluationMarks(Role.EVALUATOR, "EVAL-1", "100").getEvaluationMarks() == 100.0;
        assert service.assignEvaluationMarks(Role.EVALUATOR, "EVAL-1", "").getEvaluationMarks() == null;
        assert storage.readFile("EVAL-1/proposal_v1.pdf") != null;
        assert storage.readFile("EVAL-1/proposal_v2.pdf") == null;
        try {
            service.updateProject(Role.EVALUATOR, "EVAL-1", "Unauthorized edit", "Team", 2,
                    "Dr. Ali", ProjectStatus.APPROVED, "2026-12-25", null, "90");
            throw new AssertionError("Evaluator edited project fields");
        } catch (SecurityException expected) {
            assert service.getProjectById("EVAL-1").getTitle().equals("Report");
        }
    }

    private static void verifyDisplayedFileReuse() {
        SystemConfig config = new SystemConfig();
        ProjectService service = new ProjectService(new InMemoryProjectRepository(), new LocalFileStorage(),
                new InAppNotificationSender(), new AccessController(), new VersionManager(),
                new InputValidator(config), config);
        ProjectRecord record = service.createProject(Role.COORDINATOR, "UI-1", "Report", "Team",
                3, "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", "report_v7.pdf", null);
        for (int version = 2; version <= 4; version++) {
            record = service.updateProject(Role.COORDINATOR, "UI-1", "Report", "Team",
                    3, "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", record.getLatestFileName(), null);
            assert record.getLatestFileName().equals("report_v7_v" + version + ".pdf");
        }
        record = service.updateProject(Role.COORDINATOR, "UI-1", "Report", "Team",
                3, "Dr. Ali", ProjectStatus.SUBMITTED, "2026-12-25", "new.pdf", null);
        assert record.getLatestFileName().equals("new_v5.pdf");
        ProjectRecord saved = service.getProjectById("UI-1");
        saved.setTitle("Changed externally");
        assert service.getProjectById("UI-1").getTitle().equals("Report");
    }

    private static void verifyStorageCopies() {
        LocalFileStorage storage = new LocalFileStorage();
        byte[] input = {1, 2};
        String key = storage.saveFile("P", "report.pdf", input);
        input[0] = 9;
        byte[] read = storage.readFile(key);
        assert read[0] == 1;
        read[1] = 9;
        assert storage.readFile(key)[1] == 2;
        String first = storage.saveFile("A/B", "C", new byte[]{3});
        String second = storage.saveFile("A", "B/C", new byte[]{4});
        assert !first.equals(second);
        assert storage.readFile(first)[0] == 3;
        assert storage.readFile(second)[0] == 4;
        assert storage.deleteFile(first) && storage.readFile(first) == null;
        assert storage.readFile(second)[0] == 4;
    }

    private static void verifySupervisorCapacity() {
        SystemConfig config = new SystemConfig(2, 4, 1, 1024L, 3, java.time.LocalDate.of(2025, 1, 1));
        InMemoryProjectRepository repository = new InMemoryProjectRepository();
        ProjectService service = new ProjectService(
                repository, new LocalFileStorage(), new InAppNotificationSender(), new AccessController(),
                new VersionManager(), new InputValidator(config), config
        );

        service.createProject(
                Role.COORDINATOR, "FULL", "Current project", "Team A", 3, "Dr. Sana",
                ProjectStatus.SUBMITTED, "2026-12-25", "proposal.pdf", null
        );
        ProjectRecord rejected = service.createProject(
                Role.COORDINATOR, "WAITING", "Rejected project", "Team B", 3, "Dr. Sana",
                ProjectStatus.REJECTED, "2026-12-25", "proposal.pdf", null
        );
        assert repository.countBySupervisor("dr. sana") == 1;

        try {
            reviseStatus(service, rejected, "dr. sana", ProjectStatus.SUBMITTED);
            throw new AssertionError("Reactivated a project for a supervisor already at capacity");
        } catch (IllegalStateException expected) {
            ProjectRecord unchanged = service.getProjectById("WAITING");
            assert unchanged.getStatus() == ProjectStatus.REJECTED;
            assert unchanged.getVersionNumber() == rejected.getVersionNumber();
        }

        ProjectRecord current = service.getProjectById("FULL");
        assert reviseStatus(service, current, "DR. SANA", ProjectStatus.APPROVED).getStatus() == ProjectStatus.APPROVED;
        reviseStatus(service, current, "Dr. Sana", ProjectStatus.REJECTED);
        assert repository.countBySupervisor("Dr. Sana") == 0;

        ProjectRecord revived = reviseStatus(service, rejected, "Dr. Sana", ProjectStatus.SUBMITTED);
        assert revived.getStatus() == ProjectStatus.SUBMITTED;
        assert repository.countBySupervisor("Dr. Sana") == 1;

        // Reassigning a rejected project must not take a slot for the receiving supervisor.
        ProjectRecord move = service.createProject(
                Role.COORDINATOR, "MOVE", "Other rejected project", "Team C", 3, "Dr. Ali",
                ProjectStatus.REJECTED, "2026-12-25", "proposal.pdf", null
        );
        assert reviseStatus(service, move, "Dr. Sana", null).getSupervisorName().equals("Dr. Sana");
        assert repository.countBySupervisor("Dr. Sana") == 1;
    }

    private static ProjectRecord reviseStatus(
            ProjectService service, ProjectRecord project, String supervisor, ProjectStatus status
    ) {
        return service.updateProject(
                Role.COORDINATOR, project.getProjectId(), project.getTitle(), project.getGroupName(),
                project.getGroupSize(), supervisor, status, project.getSubmissionDeadline().toString(),
                null, null
        );
    }
}
