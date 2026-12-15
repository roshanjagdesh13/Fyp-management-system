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

        System.out.println("All tests passed.");
    }
}
