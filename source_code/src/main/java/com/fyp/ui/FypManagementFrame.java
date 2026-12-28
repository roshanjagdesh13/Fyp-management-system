package com.fyp.ui;

import com.fyp.config.SystemConfig;
import com.fyp.model.ProjectRecord;
import com.fyp.model.ProjectStatus;
import com.fyp.model.Role;
import com.fyp.notification.InAppNotificationSender;
import com.fyp.service.ProjectService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public final class FypManagementFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    // Swing's serialization is not used by this application; these services are live dependencies.
    @SuppressWarnings("serial")
    private final ProjectService projectService;
    @SuppressWarnings("serial")
    private final InAppNotificationSender notificationSender;
    @SuppressWarnings("serial")
    private final SystemConfig config;

    private final JComboBox<Role> roleCombo = new JComboBox<>(Role.values());
    private final JTextField projectIdField = new JTextField(12);
    private final JTextField titleField = new JTextField(20);
    private final JTextField groupNameField = new JTextField(15);
    private final JTextField groupSizeField = new JTextField(5);
    private final JTextField supervisorField = new JTextField(15);
    private final JComboBox<ProjectStatus> statusCombo = new JComboBox<>(ProjectStatus.values());
    private final JTextField deadlineField = new JTextField(12);
    private final JTextField fileNameField = new JTextField(15);
    private final JTextField marksField = new JTextField(8);
    private final JButton assignMarksBtn = new JButton("Assign Marks");

    private final DefaultTableModel tableModel;
    private final JTable projectTable;
    private final JTextArea logArea = new JTextArea(5, 60);

    public FypManagementFrame(
            ProjectService projectService,
            InAppNotificationSender notificationSender,
            SystemConfig config
    ) {
        super("FYP Management System");
        this.projectService = projectService;
        this.notificationSender = notificationSender;
        this.config = config;

        String[] columns = {
                "Project ID", "Title", "Group Name", "Group Size",
                "Supervisor", "Status", "Deadline", "Version", "File", "Marks"
        };
        this.tableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        this.projectTable = new JTable(tableModel);

        initLayout();
        wireEvents();
        refreshTable();
    }

    private void initLayout() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1080, 680);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        topBar.setBorder(BorderFactory.createTitledBorder("User Role"));
        topBar.add(new JLabel("Current Role:"));
        roleCombo.setSelectedItem(Role.COORDINATOR);
        topBar.add(roleCombo);
        topBar.add(new JLabel(
                "Group Size: " + config.getMinGroupSize() + "-" + config.getMaxGroupSize()
                        + " | Max Projects per Supervisor: " + config.getMaxSupervisionLoad()
                        + " | Date Format: YYYY-MM-DD"
        ));
        add(topBar, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));

        JPanel formPanel = new JPanel(new GridLayout(5, 4, 8, 8));
        formPanel.setBorder(BorderFactory.createTitledBorder("Project Details"));

        formPanel.add(new JLabel("Project ID:"));
        formPanel.add(projectIdField);
        formPanel.add(new JLabel("Project Title:"));
        formPanel.add(titleField);

        formPanel.add(new JLabel("Group Name:"));
        formPanel.add(groupNameField);
        formPanel.add(new JLabel("Group Size:"));
        formPanel.add(groupSizeField);

        formPanel.add(new JLabel("Supervisor Name:"));
        formPanel.add(supervisorField);
        formPanel.add(new JLabel("Status:"));
        formPanel.add(statusCombo);

        formPanel.add(new JLabel("Deadline (YYYY-MM-DD):"));
        formPanel.add(deadlineField);
        formPanel.add(new JLabel("Deliverable File:"));
        formPanel.add(fileNameField);

        formPanel.add(new JLabel("Evaluation Marks (0-100):"));
        formPanel.add(marksField);
        formPanel.add(new JLabel(""));
        formPanel.add(new JLabel(""));

        JButton createBtn = new JButton("Create");
        JButton readBtn = new JButton("Refresh / Read");
        JButton updateBtn = new JButton("Update");
        JButton deleteBtn = new JButton("Delete");
        JButton clearBtn = new JButton("Clear Form");

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        buttonPanel.add(createBtn);
        buttonPanel.add(readBtn);
        buttonPanel.add(updateBtn);
        buttonPanel.add(assignMarksBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(clearBtn);

        JPanel formContainer = new JPanel(new BorderLayout());
        formContainer.add(formPanel, BorderLayout.CENTER);
        formContainer.add(buttonPanel, BorderLayout.SOUTH);

        centerPanel.add(formContainer, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(projectTable), BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        logArea.setEditable(false);
        JPanel logPanel = new JPanel(new BorderLayout());
        logPanel.setBorder(BorderFactory.createTitledBorder("System Activity & Notifications Log"));
        logPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);
        add(logPanel, BorderLayout.SOUTH);

        createBtn.addActionListener(e -> handleCreate());
        readBtn.addActionListener(e -> refreshTable());
        updateBtn.addActionListener(e -> handleUpdate());
        assignMarksBtn.addActionListener(e -> handleAssignMarks());
        deleteBtn.addActionListener(e -> handleDelete());
        clearBtn.addActionListener(e -> clearForm());
    }

    private void wireEvents() {
        roleCombo.addActionListener(e -> updateMarksField());
        updateMarksField();
        projectTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = projectTable.getSelectedRow();
                if (row >= 0) {
                    projectIdField.setText(String.valueOf(tableModel.getValueAt(row, 0)));
                    titleField.setText(String.valueOf(tableModel.getValueAt(row, 1)));
                    groupNameField.setText(String.valueOf(tableModel.getValueAt(row, 2)));
                    groupSizeField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
                    supervisorField.setText(String.valueOf(tableModel.getValueAt(row, 4)));
                    statusCombo.setSelectedItem(ProjectStatus.valueOf(String.valueOf(tableModel.getValueAt(row, 5))));
                    deadlineField.setText(String.valueOf(tableModel.getValueAt(row, 6)));
                    fileNameField.setText(String.valueOf(tableModel.getValueAt(row, 8)));
                    Object marksVal = tableModel.getValueAt(row, 9);
                    marksField.setText(marksVal == null ? "" : String.valueOf(marksVal));
                }
            }
        });
    }

    private void updateMarksField() {
        boolean canAssign = projectService.canAssignMarks((Role) roleCombo.getSelectedItem());
        marksField.setEditable(canAssign);
        assignMarksBtn.setEnabled(canAssign);
    }

    private int parseGroupSizeInput() {
        try {
            return Integer.parseInt(groupSizeField.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Group Size must be a valid whole number.");
        }
    }

    private void handleCreate() {
        try {
            Role role = (Role) roleCombo.getSelectedItem();
            int size = parseGroupSizeInput();
            ProjectRecord created = projectService.createProject(
                    role,
                    projectIdField.getText(),
                    titleField.getText(),
                    groupNameField.getText(),
                    size,
                    supervisorField.getText(),
                    (ProjectStatus) statusCombo.getSelectedItem(),
                    deadlineField.getText(),
                    fileNameField.getText(),
                    marksField.isEditable() ? marksField.getText() : null
            );
            refreshTable();
            showInfo("Created project record: " + created.getProjectId());
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void handleUpdate() {
        try {
            Role role = (Role) roleCombo.getSelectedItem();
            int size = parseGroupSizeInput();
            ProjectRecord updated = projectService.updateProject(
                    role,
                    projectIdField.getText(),
                    titleField.getText(),
                    groupNameField.getText(),
                    size,
                    supervisorField.getText(),
                    (ProjectStatus) statusCombo.getSelectedItem(),
                    deadlineField.getText(),
                    fileNameField.getText(),
                    marksField.isEditable() ? marksField.getText() : null
            );
            refreshTable();
            showInfo("Updated project record: " + updated.getProjectId() + " (v" + updated.getVersionNumber() + ")");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void handleAssignMarks() {
        try {
            Role role = (Role) roleCombo.getSelectedItem();
            ProjectRecord record = projectService.assignEvaluationMarks(
                    role, projectIdField.getText(), marksField.getText());
            refreshTable();
            showInfo("Evaluation marks updated: " + record.getProjectId());
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void handleDelete() {
        try {
            Role role = (Role) roleCombo.getSelectedItem();
            String id = projectIdField.getText().trim();
            if (id.isEmpty()) {
                throw new IllegalArgumentException("Select a row or enter a Project ID to delete.");
            }
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Delete FYP record '" + id + "'?",
                    "Confirm Deletion",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                projectService.deleteProject(role, id);
                refreshTable();
                clearForm();
                showInfo("Deleted project record: " + id);
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<ProjectRecord> records = projectService.getAllProjects();
        for (ProjectRecord r : records) {
            tableModel.addRow(new Object[]{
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
            });
        }
        StringBuilder sb = new StringBuilder();
        for (String entry : notificationSender.getDeliveryLog()) {
            sb.append(entry).append("\n");
        }
        logArea.setText(sb.toString());
    }

    private void clearForm() {
        projectIdField.setText("");
        titleField.setText("");
        groupNameField.setText("");
        groupSizeField.setText("");
        supervisorField.setText("");
        statusCombo.setSelectedItem(ProjectStatus.SUBMITTED);
        deadlineField.setText("");
        fileNameField.setText("");
        marksField.setText("");
        projectTable.clearSelection();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Validation / Operation Error", JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }
}
