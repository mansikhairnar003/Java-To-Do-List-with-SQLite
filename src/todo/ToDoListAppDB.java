package todo;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class ToDoListAppDB {
    private JFrame frame;
    private DefaultListModel<String> taskListModel;
    private JList<String> taskList;
    private JTextField taskField;

    private Connection conn;

    public ToDoListAppDB() {
        // Connect to DB
        connectDB();
        createTableIfNotExists();

        frame = new JFrame("To-Do List (DB)");
        frame.setSize(400, 500);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        // Top
        JPanel topPanel = new JPanel();
        taskField = new JTextField(20);
        JButton addButton = new JButton("Add");
        topPanel.add(taskField);
        topPanel.add(addButton);
        frame.add(topPanel, BorderLayout.NORTH);

        // Center
        taskListModel = new DefaultListModel<>();
        taskList = new JList<>(taskListModel);
        JScrollPane scrollPane = new JScrollPane(taskList);
        frame.add(scrollPane, BorderLayout.CENTER);

        // Bottom
        JPanel bottomPanel = new JPanel();
        JButton deleteButton = new JButton("Delete");
        JButton doneButton = new JButton("Mark Done");
        bottomPanel.add(doneButton);
        bottomPanel.add(deleteButton);
        frame.add(bottomPanel, BorderLayout.SOUTH);

        // Load tasks from DB
        loadTasksFromDB();

        // Actions
        addButton.addActionListener(e -> addTask());
        deleteButton.addActionListener(e -> deleteTask());
        doneButton.addActionListener(e -> markTaskDone());

        frame.setVisible(true);
    }

    // DB Connect
    private void connectDB() {
        try {
            conn = DriverManager.getConnection("jdbc:sqlite:tasks.db");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Table creation
    private void createTableIfNotExists() {
        String sql = "CREATE TABLE IF NOT EXISTS tasks (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "description TEXT NOT NULL," +
                     "done BOOLEAN DEFAULT 0)";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Load tasks
    private void loadTasksFromDB() {
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT * FROM tasks");
            while (rs.next()) {
                String task = rs.getBoolean("done") ? "[Done] " : "";
                task += rs.getString("description") + " (ID:" + rs.getInt("id") + ")";
                taskListModel.addElement(task);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Add task
    private void addTask() {
        String text = taskField.getText().trim();
        if (!text.isEmpty()) {
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO tasks (description) VALUES (?)")) {
                ps.setString(1, text);
                ps.executeUpdate();
                taskField.setText("");
                taskListModel.clear();
                loadTasksFromDB();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // Delete task
    private void deleteTask() {
        int index = taskList.getSelectedIndex();
        if (index != -1) {
            String selected = taskListModel.getElementAt(index);
            int id = extractId(selected);
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM tasks WHERE id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                taskListModel.remove(index);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // Mark task done
    private void markTaskDone() {
        int index = taskList.getSelectedIndex();
        if (index != -1) {
            String selected = taskListModel.getElementAt(index);
            int id = extractId(selected);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE tasks SET done=1 WHERE id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                taskListModel.set(index, "[Done] " + selected.split(" \\(ID")[0] + " (ID:" + id + ")");
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // Extract ID from task string
    private int extractId(String taskString) {
        try {
            int idIndex = taskString.lastIndexOf("ID:");
            String idStr = taskString.substring(idIndex + 3, taskString.length() - 1);
            return Integer.parseInt(idStr);
        } catch (Exception e) {
            return -1;
        }
    }

    public static void main(String[] args) {
    	SwingUtilities.invokeLater(new Runnable() {
    	    public void run() {
    	        new ToDoListAppDB();
    	    }
    	});

    }
}
