package com.fyp;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import com.fyp.model.Role;

public class SwingSmokeTest {
    public static void main(String[] args) throws Exception {
        MainApp.main(args);
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = null;
            for (Window window : Window.getWindows()) {
                if (window instanceof JFrame candidate && candidate.isShowing()) frame = candidate;
            }
            if (frame == null) throw new AssertionError("MainApp did not show a frame");
            try {
                List<JTextField> fields = components(frame, JTextField.class);
                JTable table = components(frame, JTable.class).get(0);
                require(fields.size() == 8, "form field count");
                String[] values = {"UI-1", "Report", "Team", "3", "Dr. Ali",
                        "2026-12-25", "proposal.pdf", "80"};
                for (int i = 0; i < values.length; i++) fields.get(i).setText(values[i]);
                act(frame, "Create", List.of("Success"));
                require(table.getRowCount() == 1, "created visible row");
                require("proposal_v1.pdf".equals(table.getValueAt(0, 8)), "created filename");
                for (int version = 2; version <= 4; version++) {
                    table.setRowSelectionInterval(0, 0);
                    fields.get(1).setText("Revised " + version);
                    act(frame, "Update", List.of("Success"));
                    require(("proposal_v" + version + ".pdf").equals(table.getValueAt(0, 8)),
                            "updated filename without repeated suffix");
                    require(Integer.valueOf(version).equals(table.getValueAt(0, 7)), "version number");
                }
                JComboBox<?> role = components(frame, JComboBox.class).get(0);
                role.setSelectedItem(Role.EVALUATOR);
                table.setRowSelectionInterval(0, 0);
                fields.get(1).setText("Must not change from marks action");
                fields.get(7).setText("90.5");
                act(frame, "Assign Marks", List.of("Success"));
                require(Double.valueOf(90.5).equals(table.getValueAt(0, 9)), "evaluator saves only marks");
                require("Revised 4".equals(table.getValueAt(0, 1)), "evaluator cannot edit title through marks");
                require(Integer.valueOf(4).equals(table.getValueAt(0, 7)), "marks do not increment deliverable version");
                role.setSelectedItem(Role.STUDENT);
                require(!fields.get(7).isEditable(), "student marks read-only");
                require(!components(frame, JButton.class).stream().filter(b -> "Assign Marks".equals(b.getText()))
                        .findFirst().orElseThrow().isEnabled(), "student assign marks disabled");
                role.setSelectedItem(Role.COORDINATOR);
                require(fields.get(7).isEditable(), "coordinator marks editable");
                table.setRowSelectionInterval(0, 0);
                act(frame, "Delete", List.of("Confirm Deletion", "Success"));
                require(table.getRowCount() == 0, "deleted visible row");
                System.out.println("PASS Swing launch, create, repeated updates, role controls and deletion");
            } finally {
                frame.dispose();
            }
        });
    }

    private static void act(JFrame frame, String button, List<String> expected) {
        List<String> observed = new ArrayList<>();
        Timer closer = new Timer(50, event -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof JDialog dialog && dialog.isShowing()) {
                    List<JOptionPane> panes = components(dialog, JOptionPane.class);
                    if (!panes.isEmpty()) {
                        observed.add(dialog.getTitle());
                        panes.get(0).setValue(JOptionPane.YES_OPTION);
                    }
                }
            }
        });
        closer.start();
        try {
            components(frame, JButton.class).stream().filter(b -> button.equals(b.getText()))
                    .findFirst().orElseThrow().doClick();
        } finally {
            closer.stop();
        }
        require(observed.equals(expected), "unexpected dialogs for " + button + ": " + observed);
    }

    private static <T extends Component> List<T> components(Component root, Class<T> type) {
        List<T> found = new ArrayList<>();
        if (type.isInstance(root)) found.add(type.cast(root));
        if (root instanceof Container parent) {
            for (Component child : parent.getComponents()) found.addAll(components(child, type));
        }
        return found;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
