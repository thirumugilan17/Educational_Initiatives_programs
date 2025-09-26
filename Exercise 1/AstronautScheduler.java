import java.util.*;
class Task {
    private String description;
    private String startTime;
    private String endTime;
    private String priority;
    private boolean completed;

    public Task(String description, String startTime, String endTime, String priority) {
        this.description = description;
        this.startTime = startTime;
        this.endTime = endTime;
        this.priority = priority;
        this.completed = false;
    }

    public String getDescription() { return description; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getPriority() { return priority; }
    public boolean isCompleted() { return completed; }
    public void markCompleted() { this.completed = true; }

    @Override
    public String toString() {
        return startTime + " - " + endTime + ": " + description +
                " [" + priority + "]" +
                (completed ? "Completed" : "");
    }
}


class TaskFactory {
    public static Task createTask(String desc, String start, String end, String priority) {
        return new Task(desc, start, end, priority);
    }
}
class TaskDecorator extends Task {
    private Task task;

    public TaskDecorator(Task task) {
        super(task.getDescription(), task.getStartTime(), task.getEndTime(), task.getPriority());
        this.task = task;
    }

    @Override
    public String toString() {
        return task.toString() + " (Decorated)";
    }
}
class TimeAdapter {
    public static String convertTo24Hour(String time) {
        try {
            time = time.toUpperCase();
            if (time.contains("AM") || time.contains("PM")) {
                boolean isPM = time.contains("PM");
                time = time.replace("AM", "").replace("PM", "").trim();
                String[] parts = time.split(":");
                int hour = Integer.parseInt(parts[0]);
                int minute = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;

                if (isPM && hour != 12) hour += 12;
                if (!isPM && hour == 12) hour = 0;

                return String.format("%02d:%02d", hour, minute);
            }
        } catch (Exception e) {
            return time;
        }
        return time;
    }
}
interface Observer {
    void update(String message);
}

class ConflictNotifier implements Observer {
    @Override
    public void update(String message) {
        System.out.println("Conflict Alert: " + message);
    }
}
interface SortStrategy {
    void sort(List<Task> tasks);
}

class SortByStartTime implements SortStrategy {
    public void sort(List<Task> tasks) {
        tasks.sort(Comparator.comparing(Task::getStartTime));
    }
}

class SortByPriority implements SortStrategy {
    public void sort(List<Task> tasks) {
        tasks.sort(Comparator.comparing(Task::getPriority));
    }
}
class ScheduleManager {
    private static ScheduleManager instance;
    private List<Task> tasks;
    private List<Observer> observers;
    private SortStrategy sortStrategy;

    private ScheduleManager() {
        tasks = new ArrayList<>();
        observers = new ArrayList<>();
        sortStrategy = new SortByStartTime();
    }

    public static ScheduleManager getInstance() {
        if (instance == null) instance = new ScheduleManager();
        return instance;
    }

    public void addObserver(Observer obs) { observers.add(obs); }

    private void notifyObservers(String msg) {
        for (Observer obs : observers) obs.update(msg);
    }

    public void setSortStrategy(SortStrategy strategy) {
        this.sortStrategy = strategy;
    }

    public void addTask(Task task) {
        for (Task t : tasks) {
            if (!(task.getEndTime().compareTo(t.getStartTime()) <= 0 ||
                    task.getStartTime().compareTo(t.getEndTime()) >= 0)) {
                notifyObservers("Task \"" + task.getDescription() +
                        "\" conflicts with \"" + t.getDescription() + "\"");
                return;
            }
        }
        tasks.add(task);
        System.out.println("Task added successfully: " + task.getDescription());
    }

    public void removeTask(String desc) {
        Task found = null;
        for (Task t : tasks) {
            if (t.getDescription().equalsIgnoreCase(desc)) {
                found = t;
                break;
            }
        }
        if (found != null) {
            tasks.remove(found);
            System.out.println("Task removed: " + desc);
        } else {
            System.out.println("Task not found: " + desc);
        }
    }

    public void viewTasks() {
        if (tasks.isEmpty()) {
            System.out.println("No tasks scheduled.");
            return;
        }
        sortStrategy.sort(tasks);
        for (Task t : tasks) {
            System.out.println(t);
        }
    }
}
public class AstronautScheduler {
    public static void main(String[] args) {
        ScheduleManager manager = ScheduleManager.getInstance();
        manager.addObserver(new ConflictNotifier());

        // Using Adapter for time conversion
        String start1 = TimeAdapter.convertTo24Hour("7 AM");
        String end1 = TimeAdapter.convertTo24Hour("8 AM");

        Task t1 = TaskFactory.createTask("Morning Exercise", start1, end1, "High");
        manager.addTask(t1);

        Task t2 = TaskFactory.createTask("Team Meeting", "09:00", "10:00", "Medium");
        manager.addTask(t2);

        // Conflict Example
        Task t3 = TaskFactory.createTask("Training", "09:30", "10:30", "High");
        manager.addTask(t3);

        // View tasks (default sorted by start time)
        System.out.println("\nTasks (Sorted by Start Time):");
        manager.viewTasks();

        // Change strategy → sort by priority
        manager.setSortStrategy(new SortByPriority());
        System.out.println("\nTasks (Sorted by Priority):");
        manager.viewTasks();

        // Decorator → enhance task
        Task decorated = new TaskDecorator(t1);
        System.out.println("\nDecorated Task: " + decorated);

        // Remove task
        manager.removeTask("Morning Exercise");
    }
}
