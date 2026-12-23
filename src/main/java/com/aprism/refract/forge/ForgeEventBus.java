package com.aprism.refract.forge;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import net.jodah.typetools.TypeResolver;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.GenericEvent;
import net.minecraftforge.eventbus.api.ICancellableEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge event bus shim (v26.10-Alpha.3).
 *
 * <p>Semantics implemented here:
 * <ul>
 *   <li>listeners run HIGHEST → HIGH → NORMAL → LOW → LOWEST → MONITOR;
 *       within one priority they run in registration order;</li>
 *   <li>a canceled event skips every subsequent listener that does not opt in
 *       with {@code receiveCanceled = true};</li>
 *   <li>{@code post(Event)} returns whether the event ended canceled;</li>
 *   <li>Consumer-only official overloads resolve the event type from the
 *       lambda/method-reference generic argument via typetools, matching Forge
 *       EventBus 6's own resolution strategy;</li>
 *   <li>{@code unregister(target)} removes listeners owned by that target;</li>
 *   <li>listener methods are scanned across the target's class hierarchy;
 *       registering the same target twice is idempotent.</li>
 * </ul>
 *
 * <p>Bounded compatibility: Aprism executes Forge listeners synchronously.
 * Generic-event type filtering is coarse (the resolved event class is
 * matched; payload type filters are not enforced), and EventBus 6's
 * class-redefinition caches/mod-file discovery are not replicated.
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
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, false, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority,
            Consumer<T> consumer) {
        addListener(priority, false, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority,
            boolean receiveCanceled, Consumer<T> consumer) {
        Objects.requireNonNull(consumer, "consumer");
        Class<T> type = resolveConsumerEventClass(consumer);
        addListener(priority, receiveCanceled, type, consumer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> void addListener(EventPriority priority,
            boolean receiveCanceled, Class<T> type, Consumer<T> consumer) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(consumer, "consumer");
        synchronized (lock) {
            listeners.add(new Entry(type, (Consumer<Object>) (Consumer<?>) consumer, priority,
                    receiveCanceled, null));
        }
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(
            Class<F> filter, Consumer<T> consumer) {
        addGenericListener(filter, EventPriority.NORMAL, false, consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(
            Class<F> filter, EventPriority priority, Consumer<T> consumer) {
        addGenericListener(filter, priority, false, consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(
            Class<F> filter, EventPriority priority, boolean receiveCanceled,
            Consumer<T> consumer) {
        Objects.requireNonNull(consumer, "consumer");
        Class<T> type = resolveConsumerEventClass(consumer);
        addListener(priority, receiveCanceled, type, consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(
            Class<F> filter, EventPriority priority, boolean receiveCanceled,
            Class<T> eventClass, Consumer<T> consumer) {
        addListener(priority, receiveCanceled, eventClass, consumer);
    }

    /**
     * Resolves the concrete event class carried by a Java lambda or method
     * reference, matching Forge EventBus 6's typetools-based approach.
     */
    @SuppressWarnings("unchecked")
    private static <T extends Event> Class<T> resolveConsumerEventClass(
            Consumer<T> consumer) {
        Class<?> resolved = TypeResolver.resolveRawArgument(Consumer.class,
                consumer.getClass());
        if (resolved == null || resolved == TypeResolver.Unknown.class
                || !Event.class.isAssignableFrom(resolved)) {
            throw new IllegalArgumentException(
                    "Unable to resolve Forge event class from Consumer "
                            + consumer.getClass().getName()
                            + "; use addListener(EventPriority, boolean, Class, Consumer)");
        }
        return (Class<T>) resolved;
    }

    @Override
    public boolean post(Event event) {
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
            event.setPhase(entry.priority);
            if (isCanceled(event) && !entry.receiveCanceled) {
                continue;
            }
            entry.consumer.accept(event);
        }
        return isCanceled(event);
    }

    private static boolean isCanceled(Event event) {
        if (event instanceof ICancellableEvent cancellable) {
            return cancellable.isCanceled();
        }
        return false;
    }

    @Override
    public void register(Object target) {
        Objects.requireNonNull(target, "target");
        synchronized (lock) {
            // Official-style mods may call modBus.register(this) in their own
            // constructor; the bridge also registers the @Mod instance after
            // construction. Keep registration idempotent per target.
            if (listeners.stream().anyMatch(entry -> entry.owner == target)) {
                return;
            }
        }
        // Alpha.9: Class targets register static @SubscribeEvent methods
        // (used by @Mod.EventBusSubscriber discovery).
        boolean classTarget = target instanceof Class<?>;
        Class<?> clazz = classTarget ? (Class<?>) target : target.getClass();
        Object receiver = classTarget ? null : target;
        for (Class<?> current = clazz; current != null && current != Object.class;
                current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
                if (annotation == null) {
                    continue;
                }
                if (classTarget && !Modifier.isStatic(method.getModifiers())) {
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
                        method.invoke(receiver, event);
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

    @Override
    public void shutdown() {
        synchronized (lock) {
            listeners.clear();
        }
    }

    @Override
    public void start() {
        // No-op: listeners are active as soon as they are registered.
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