package net.minecraftforge.eventbus.api;

import java.util.function.Consumer;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: the event bus injected into Forge mod constructors and the
 * global {@code MinecraftForge.EVENT_BUS}. Backed by {@code ForgeEventBus}.
 *
 * <p>v26.10-Alpha.2 aligns the surface with the common Forge listener forms:
 * priority-aware {@code addListener} overloads, {@code @SubscribeEvent}
 * registration by instance, {@code unregister}, and a boolean
 * {@code post} returning whether the event ended canceled.
 *
 * @author AprismLab@StarsailsClover
 */
public interface IEventBus {

    /**
     * Registers an event listener at NORMAL priority that does not receive
     * canceled events.
     *
     * @param type     the event class
     * @param consumer the listener
     * @param <T>      the event type
     */
    default <T> void addListener(Class<T> type, Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, false, type, consumer);
    }

    /**
     * Registers an event listener at the given priority.
     *
     * @param priority the listener priority
     * @param type     the event class
     * @param consumer the listener
     * @param <T>      the event type
     */
    default <T> void addListener(EventPriority priority, Class<T> type,
            Consumer<T> consumer) {
        addListener(priority, false, type, consumer);
    }

    /**
     * Registers an event listener with explicit receive-canceled state.
     *
     * @param receiveCanceled whether the listener is invoked after cancellation
     * @param type            the event class
     * @param consumer        the listener
     * @param <T>             the event type
     */
    default <T> void addListener(boolean receiveCanceled, Class<T> type,
            Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, receiveCanceled, type, consumer);
    }

    /**
     * Registers an event listener with full options.
     *
     * @param priority        the listener priority
     * @param receiveCanceled whether the listener is invoked after cancellation
     * @param type            the event class
     * @param consumer        the listener
     * @param <T>             the event type
     */
    <T> void addListener(EventPriority priority, boolean receiveCanceled,
            Class<T> type, Consumer<T> consumer);

    //GitHub@AprismLab | AprismLab@StarsailsClover

    /**
     * Registers a generic event listener invoked for any posted event.
     *
     * @param consumer the listener
     */
    void addGenericListener(Consumer<Object> consumer);

    /**
     * Posts an event to all matching listeners in priority order.
     *
     * @param event the event instance
     * @return true when the event ended canceled
     */
    boolean post(Object event);

    /**
     * Registers all {@code @SubscribeEvent}-annotated methods on the target.
     *
     * @param target the object whose annotated methods to register
     */
    void register(Object target);

    /**
     * Removes every listener previously registered by {@code register(target)}.
     *
     * @param target the object to unregister
     */
    default void unregister(Object target) {
    }
}