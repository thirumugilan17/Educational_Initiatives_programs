import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AstronautSchedulerApp {

    public static void main(String[] args) {
        ConsoleUI ui = new ConsoleUI();
        ui.start();
    }
    static class ConsoleUI {
        private final Scanner scanner = new Scanner(System.in);
        private final ScheduleManager manager = ScheduleManager.getInstance();
        private final Logger logger = Logger.getLogger(ConsoleUI.class.getName());

        ConsoleUI() {
            manager.addObserver(new ConsoleNotifier());
        }

        void start() {
            printHeader();
            MenuOption option;
            do {
                printMenu();
                String input = scanner.nextLine().trim();
                option = MenuOption.from(input);
                try {
                    switch (option) {
                        case ADD: handleAdd(); break;
                        case REMOVE: handleRemove(); break;
                        case VIEW: handleViewAll(); break;
                        case EDIT: handleEdit(); break;
                        case COMPLETE: handleMarkCompleted(); break;
                        case VIEW_BY_PRIORITY: handleViewByPriority(); break;
                        case EXIT:
                            System.out.println("Exiting. Goodbye!");
                            break;
                        default:
                            System.out.println("Invalid option. Please try again.");
                    }
                } catch (Exception ex) {
                    System.out.println("Error: " + ex.getMessage());
                    logger.log(Level.WARNING, "Operation failed", ex);
                }
            } while (option != MenuOption.EXIT);
            scanner.close();
        }

        private void printHeader() {
            System.out.println("==================================================");
            System.out.println("  Astronaut Daily Schedule Organizer (Console)   ");
            System.out.println("==================================================");
        }

        private void printMenu() {
            System.out.println("\nChoose an action:");
            System.out.println("1. Add Task");
            System.out.println("2. Remove Task");
            System.out.println("3. View All Tasks");
            System.out.println("4. Edit Task");
            System.out.println("5. Mark Task Completed");
            System.out.println("6. View Tasks By Priority");
            System.out.println("7. Exit");
            System.out.print("Enter choice (1-7): ");
        }

        private void handleAdd() {
            System.out.println("\n-- Add Task --");
            System.out.print("Description: ");
            String desc = scanner.nextLine().trim();
            System.out.print("Start Time (HH:mm): ");
            String start = scanner.nextLine().trim();
            System.out.print("End Time (HH:mm): ");
            String end = scanner.nextLine().trim();
            System.out.print("Priority (High/Medium/Low): ");
            String priority = scanner.nextLine().trim();

            Task t = TaskFactory.createTask(desc, start, end, priority);
            if (t == null) return;

            try {
                manager.addTask(t);
                System.out.println("Task added successfully.");
            } catch (TaskConflictException e) {
                System.out.println("Error: Task conflicts with existing task \"" + e.getConflictingTaskName() + "\"");
            }
        }

        private void handleRemove() {
            System.out.print("\nEnter exact task description to remove: ");
            String desc = scanner.nextLine().trim();
            try {
                manager.removeTask(desc);
                System.out.println("Task removed successfully.");
            } catch (TaskNotFoundException e) {
                System.out.println("Error: Task not found.");
            }
        }

        private void handleViewAll() {
            System.out.println("\n-- All Tasks --");
            List<Task> tasks = manager.viewTasks();
            if (tasks.isEmpty()) {
                System.out.println("No tasks scheduled for the day.");
            } else {
                tasks.forEach(t -> System.out.println(t.toDisplayString()));
            }
        }

        private void handleEdit() {
            System.out.print("\nEnter exact task description to edit: ");
            String desc = scanner.nextLine().trim();
            try {
                Task existing = manager.getTaskByDescription(desc);

                System.out.println("Leave blank to keep current value.");
                System.out.print("New Description (" + existing.getDescription() + "): ");
                String newDesc = scanner.nextLine().trim();
                System.out.print("New Start Time (" + existing.getStartTime().format(Task.TIME_FORMATTER) + "): ");
                String newStart = scanner.nextLine().trim();
                System.out.print("New End Time (" + existing.getEndTime().format(Task.TIME_FORMATTER) + "): ");
                String newEnd = scanner.nextLine().trim();
                System.out.print("New Priority (" + existing.getPriority() + "): ");
                String newPriority = scanner.nextLine().trim();

                Task updated = TaskFactory.createTask(
                        newDesc.isEmpty() ? existing.getDescription() : newDesc,
                        newStart.isEmpty() ? existing.getStartTime().format(Task.TIME_FORMATTER) : newStart,
                        newEnd.isEmpty() ? existing.getEndTime().format(Task.TIME_FORMATTER) : newEnd,
                        newPriority.isEmpty() ? existing.getPriority() : newPriority
                );
                manager.editTask(desc, updated);
                System.out.println("Task updated successfully.");
            } catch (TaskNotFoundException e) {
                System.out.println("Error: Task not found.");
            } catch (TaskConflictException e) {
                System.out.println("Error: Updated task conflicts with \"" + e.getConflictingTaskName() + "\"");
            }
        }

        private void handleMarkCompleted() {
            System.out.print("\nEnter task description to mark completed: ");
            String desc = scanner.nextLine().trim();
            try {
                manager.markTaskCompleted(desc);
                System.out.println("Task marked as completed.");
            } catch (TaskNotFoundException e) {
                System.out.println("Error: Task not found.");
            }
        }

        private void handleViewByPriority() {
            System.out.print("\nEnter Priority (High/Medium/Low): ");
            String priority = scanner.nextLine().trim();
            try {
                List<Task> list = manager.viewTasksByPriority(priority);
                if (list.isEmpty()) {
                    System.out.println("No tasks with priority " + priority);
                } else {
                    list.forEach(t -> System.out.println(t.toDisplayString()));
                }
            } catch (Exception e) {
                System.out.println("Error: Invalid priority.");
            }
        }
    }
    enum MenuOption {
        ADD("1"), REMOVE("2"), VIEW("3"), EDIT("4"),
        COMPLETE("5"), VIEW_BY_PRIORITY("6"), EXIT("7"), UNKNOWN("");

        private final String key;
        MenuOption(String k) { this.key = k; }
        static MenuOption from(String input) {
            for (MenuOption m : values()) if (m.key.equals(input)) return m;
            return UNKNOWN;
        }
    }
    static class Task {
        static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

        private final String description;
        private final LocalTime startTime;
        private final LocalTime endTime;
        private final Priority priority;
        private boolean completed;

        Task(String desc, LocalTime start, LocalTime end, Priority p) {
            this.description = desc;
            this.startTime = start;
            this.endTime = end;
            this.priority = p;
            this.completed = false;
        }

        public String getDescription() { return description; }
        public LocalTime getStartTime() { return startTime; }
        public LocalTime getEndTime() { return endTime; }
        public String getPriority() { return priority.name(); }
        public Priority getPriorityEnum() { return priority; }
        public boolean isCompleted() { return completed; }
        public void markCompleted() { this.completed = true; }

        public String toDisplayString() {
            String s = String.format("%s - %s: %s [%s]",
                    startTime.format(TIME_FORMATTER),
                    endTime.format(TIME_FORMATTER),
                    description, priority.name());
            return completed ? s + " (Completed)" : s;
        }
    }

    enum Priority {
        HIGH, MEDIUM, LOW;
        static Priority from(String s) {
            switch (s.trim().toUpperCase()) {
                case "HIGH": return HIGH;
                case "MEDIUM": return MEDIUM;
                case "LOW": return LOW;
                default: throw new IllegalArgumentException("Invalid priority.");
            }
        }
    }

    static class TaskFactory {
        static Task createTask(String desc, String start, String end, String priority) {
            try {
                LocalTime st = LocalTime.parse(start, Task.TIME_FORMATTER);
                LocalTime et = LocalTime.parse(end, Task.TIME_FORMATTER);
                if (!et.isAfter(st)) {
                    System.out.println("Error: End time must be after start time.");
                    return null;
                }
                return new Task(desc, st, et, Priority.from(priority));
            } catch (DateTimeParseException e) {
                System.out.println("Error: Invalid time format.");
                return null;
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
                return null;
            }
        }
    }
    static class TaskConflictException extends Exception {
        private final String conflictingTaskName;
        TaskConflictException(String msg, String name) { super(msg); this.conflictingTaskName = name; }
        String getConflictingTaskName() { return conflictingTaskName; }
    }
    static class TaskNotFoundException extends Exception {
        TaskNotFoundException(String msg) { super(msg); }
    }
    interface ScheduleObserver {
        void onConflict(Task attempted, Task conflict);
        void onTaskAdded(Task task);
        void onTaskRemoved(Task task);
        void onTaskEdited(Task oldT, Task newT);
        void onTaskCompleted(Task task);
    }

    static class ConsoleNotifier implements ScheduleObserver {
        public void onConflict(Task a, Task b) {
            System.out.println("Notifier: \"" + a.getDescription() + "\" conflicts with \"" + b.getDescription() + "\"");
        }
        public void onTaskAdded(Task t) { }
        public void onTaskRemoved(Task t) { }
        public void onTaskEdited(Task o, Task n) { System.out.println("Notifier: \"" + o.getDescription() + "\" updated."); }
        public void onTaskCompleted(Task t) { System.out.println("Notifier: \"" + t.getDescription() + "\" completed."); }
    }
    static class ScheduleManager {
        private static ScheduleManager instance;
        private final TreeSet<Task> tasks = new TreeSet<>(Comparator.comparing(Task::getStartTime));
        private final Map<String, Task> byDesc = new HashMap<>();
        private final List<ScheduleObserver> observers = new ArrayList<>();

        private ScheduleManager() {}

        public static synchronized ScheduleManager getInstance() {
            if (instance == null) instance = new ScheduleManager();
            return instance;
        }

        public synchronized void addObserver(ScheduleObserver o) { observers.add(o); }

        public synchronized void addTask(Task t) throws TaskConflictException {
            for (Task ex : tasks) {
                if (!(t.getEndTime().isBefore(ex.getStartTime()) || t.getStartTime().isAfter(ex.getEndTime()))) {
                    observers.forEach(o -> o.onConflict(t, ex));
                    throw new TaskConflictException("Conflict", ex.getDescription());
                }
            }
            tasks.add(t);
            byDesc.put(t.getDescription(), t);
            observers.forEach(o -> o.onTaskAdded(t));
        }

        public synchronized void removeTask(String desc) throws TaskNotFoundException {
            Task t = byDesc.remove(desc);
            if (t == null) throw new TaskNotFoundException("Not found");
            tasks.remove(t);
            observers.forEach(o -> o.onTaskRemoved(t));
        }

        public synchronized List<Task> viewTasks() { return new ArrayList<>(tasks); }

        public synchronized Task getTaskByDescription(String desc) throws TaskNotFoundException {
            Task t = byDesc.get(desc);
            if (t == null) throw new TaskNotFoundException("Not found");
            return t;
        }

        public synchronized void editTask(String oldDesc, Task newT) throws TaskNotFoundException, TaskConflictException {
            Task old = byDesc.get(oldDesc);
            if (old == null) throw new TaskNotFoundException("Not found");
            removeTask(oldDesc);
            try {
                addTask(newT);
                observers.forEach(o -> o.onTaskEdited(old, newT));
            } catch (TaskConflictException e) {
                addTask(old);
                throw e;
            }
        }

        public synchronized void markTaskCompleted(String desc) throws TaskNotFoundException {
            Task t = getTaskByDescription(desc);
            t.markCompleted();
            observers.forEach(o -> o.onTaskCompleted(t));
        }

        public synchronized List<Task> viewTasksByPriority(String p) {
            Priority pr = Priority.from(p);
            List<Task> result = new ArrayList<>();
            for (Task t : tasks) if (t.getPriorityEnum() == pr) result.add(t);
            return result;
        }
    }
}
