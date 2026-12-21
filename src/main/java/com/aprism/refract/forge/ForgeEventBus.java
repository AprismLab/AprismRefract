package com.aprism.refract.forge;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.ICancellableEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge event bus shim (v26.10-Alpha.2).
 *
 * <p>Semantics implemented here:
 * <ul>
 *   <li>listeners run HIGHEST → HIGH → NORMAL → LOW → LOWEST; within one
 *       priority they run in registration order;</li>
 *   <li>a canceled event skips every subsequent listener that does not opt in
 *       with {@code receiveCanceled = true};</li>
 *   <li>{@code post} returns whether the event ended canceled;</li>
 *   <li>{@code unregister(target)} removes listeners owned by that target;</li>
 *   <li>listener methods are scanned across the target's class hierarchy.</li>
 * </ul>
 *
 * <p>This is an Aprism-side event bus with Forge-compatible ordering and
 * cancellation semantics; it is not a byte-for-byte copy of Forge EventBus 6
 * (generic events, class-redefinition caching and mod-file discovery are not
 * implemented).
 *
 * @author AprismLab@StarsailsClover
 */
public final class ForgeEventBus implements IEventBus {

    private static final class Entry {
        final Class<?> type;
        final Consumer<Object> consumer;
        final EventPriority priority;
        final boolean receiveCanceled;
        final Object owner;

        Entry(Class<?> type, Consumer<Object> consumer, EventPriority priority,
                boolean receiveCanceled, Object owner) {
            this.type = type;
            this.consumer = consumer;
            this.priority = priority == null ? EventPriority.NORMAL : priority;
            this.receiveCanceled = receiveCanceled;
            this.owner = owner;
        }
    }

    private final Object lock = new Object();
    private final List<Entry> listeners = new ArrayList<>();

    @Override
    public <T> void addListener(Class<T> type, Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, false, type, consumer);
    }

    @Override
    public <T> void addListener(EventPriority priority, Class<T> type,
            Consumer<T> consumer) {
        addListener(priority, false, type, consumer);
    }

    @Override
    public <T> void addListener(boolean receiveCanceled, Class<T> type,
            Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, receiveCanceled, type, consumer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> void addListener(EventPriority priority, boolean receiveCanceled,
            Class<T> type, Consumer<T> consumer) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(consumer, "consumer");
        synchronized (lock) {
            listeners.add(new Entry(type, (Consumer<Object>) consumer, priority,
                    receiveCanceled, null));
        }
    }

    @Override
    public void addGenericListener(Consumer<Object> consumer) {
        addListener(EventPriority.NORMAL, false, Object.class, consumer);
    }

    @Override
    public boolean post(Object event) {
        Objects.requireNonNull(event, "event");
        List<Entry> snapshot;
        synchronized (lock) {
            snapshot = new ArrayList<>(listeners);
        }
        // List.sort is stable: equal priorities keep registration order.
        snapshot.sort(Comparator.comparingInt(e -> e.priority.ordinal()));
        for (Entry entry : snapshot) {
            if (!entry.type.isInstance(event)) {
                continue;
            }
            if (isCanceled(event) && !entry.receiveCanceled) {
                continue;
            }
            entry.consumer.accept(event);
        }
        return isCanceled(event);
    }

    private static boolean isCanceled(Object event) {
        if (event instanceof ICancellableEvent cancellable) {
            return cancellable.isCanceled();
        }
        return false;
    }

    @Override
    public void register(Object target) {
        Objects.requireNonNull(target, "target");
        Class<?> clazz = target.getClass();
        for (Class<?> current = clazz; current != null && current != Object.class;
                current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
                if (annotation == null) {
                    continue;
                }
                Class<?>[] params = method.getParameterTypes();
                if (params.length != 1) {
                    continue;
                }
                if (!method.trySetAccessible()) {
                    method.setAccessible(true);
                }
                Class<?> eventType = params[0];
                Consumer<Object> wrapper = event -> {
                    try {
                        method.invoke(target, event);
                    } catch (ReflectiveOperationException e) {
                        Throwable cause = e.getCause() != null ? e.getCause() : e;
                        throw new RuntimeException("@SubscribeEvent method "
                                + method.getName() + " on " + clazz.getName()
                                + " threw during event dispatch", cause);
                    }
                };
                synchronized (lock) {
                    listeners.add(new Entry(eventType, wrapper, annotation.priority(),
                            annotation.receiveCanceled(), target));
                }
            }
        }
    }

    @Override
    public void unregister(Object target) {
        if (target == null) {
            return;
        }
        synchronized (lock) {
            listeners.removeIf(entry -> entry.owner == target);
        }
    }

    /**
     * @return number of currently registered listeners (diagnostics/tests)
     */
    public int listenerCount() {
        synchronized (lock) {
            return listeners.size();
        }
    }
}