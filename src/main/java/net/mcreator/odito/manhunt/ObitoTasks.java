package net.mcreator.odito.manhunt;

import java.util.ArrayList;
import java.util.List;

/**
 * Планировщик покадровых эффектов техник (рывки, волны, снаряды, призыв, таймеры).
 * Каждый серверный тик вызывается {@link #tick()}; задача возвращает true, если должна продолжаться.
 */
public final class ObitoTasks {

    @FunctionalInterface
    public interface Task {
        boolean tick();
    }

    private static final List<Task> TASKS = new ArrayList<>();

    private ObitoTasks() {
    }

    public static void add(Task task) {
        TASKS.add(task);
    }

    public static void tick() {
        if (TASKS.isEmpty()) {
            return;
        }
        List<Task> running = new ArrayList<>(TASKS);
        TASKS.clear();
        for (Task task : running) {
            if (task.tick()) {
                TASKS.add(task);
            }
        }
    }
}
