package com.fyp;

import com.fyp.config.SystemConfig;
import com.fyp.notification.InAppNotificationSender;
import com.fyp.repository.InMemoryProjectRepository;
import com.fyp.repository.ProjectRepository;
import com.fyp.security.AccessController;
import com.fyp.service.InputValidator;
import com.fyp.service.ProjectService;
import com.fyp.service.VersionManager;
import com.fyp.storage.LocalFileStorage;
import com.fyp.ui.FypManagementFrame;
import javax.swing.SwingUtilities;

public class MainApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SystemConfig config = new SystemConfig();
            ProjectRepository repository = new InMemoryProjectRepository();
            LocalFileStorage storage = new LocalFileStorage();
            InAppNotificationSender notifier = new InAppNotificationSender();
            AccessController accessController = new AccessController();
            VersionManager versionManager = new VersionManager();
            InputValidator validator = new InputValidator(config);

            ProjectService service = new ProjectService(
                    repository,
                    storage,
                    notifier,
                    accessController,
                    versionManager,
                    validator,
                    config
            );

            FypManagementFrame frame = new FypManagementFrame(service, notifier, config);
            frame.setVisible(true);
        });
    }
}
