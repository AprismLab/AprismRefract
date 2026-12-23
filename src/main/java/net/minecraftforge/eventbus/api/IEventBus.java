package net.minecraftforge.eventbus.api;

import java.util.function.Consumer;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: the event bus injected into Forge mod constructors and the
 * global {@code MinecraftForge.EVENT_BUS}. Backed by {@code ForgeEventBus}.
 *
 * <p>v26.10-Alpha.3 aligns binary descriptors with official Forge EventBus
 * 6.2.33: Consumer-only {@code addListener} overloads, generic listeners,
 * {@code post(Event)}, {@code post(Event, IEventBusInvokeDispatcher)},
 * {@code fire}, {@code start}/{@code shutdown}. The Class-taking convenience
 * overloads retained from Alpha.2 remain source-compatible extensions.
 *
 * @author AprismLab@StarsailsClover
 */
public interface IEventBus {

    /**
     * Registers all {@code @SubscribeEvent}-annotated methods on the target.
     *
     * @param target the object whose annotated methods to register
     */
    void register(Object target);

    /**
     * Official Forge signature: registers a Consumer listener whose event
     * type is resolved from the lambda/method-reference generic argument.
     *
     * @param consumer the listener
     * @param <T>      the event type
     */
    <T extends Event> void addListener(Consumer<T> consumer);

    /**
     * Official Forge signature: priority-aware Consumer listener.
     *
     * @param priority the listener priority
     * @param consumer the listener
     * @param <T>      the event type
     */
    <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer);

    /**
     * Official Forge signature: priority- and cancellation-aware Consumer
     * listener.
     *
     * @param priority        the listener priority
     * @param receiveCanceled whether canceled events are delivered
     * @param consumer        the listener
     * @param <T>             the event type
     */
    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled,
            Consumer<T> consumer);

    /**
     * Official Forge signature: explicitly typed listener.
     *
     * @param priority        the listener priority
     * @param receiveCanceled whether canceled events are delivered
     * @param type            the event class
     * @param consumer        the listener
     * @param <T>             the event type
     */
    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled,
            Class<T> type, Consumer<T> consumer);

    //GitHub@AprismLab | AprismLab@StarsailsClover

    /**
     * Alpha.2 convenience overload; registers at NORMAL priority.
     *
     * @param type     the event class
     * @param consumer the listener
     * @param <T>      the event type
     */
    default <T extends Event> void addListener(Class<T> type, Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, false, type, consumer);
    }

    /**
     * Alpha.2 convenience overload; priority-aware.
     *
     * @param priority the listener priority
     * @param type     the event class
     * @param consumer the listener
     * @param <T>      the event type
     */
    default <T extends Event> void addListener(EventPriority priority, Class<T> type,
            Consumer<T> consumer) {
        addListener(priority, false, type, consumer);
    }

    /**
     * Alpha.2 convenience overload; explicit receive-canceled state.
     *
     * @param receiveCanceled whether canceled events are delivered
     * @param type            the event class
     * @param consumer        the listener
     * @param <T>             the event type
     */
    default <T extends Event> void addListener(boolean receiveCanceled, Class<T> type,
            Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, receiveCanceled, type, consumer);
    }

    /**
     * Official Forge generic listener (normal priority).
     *
     * @param filter   generic payload filter class
     * @param consumer listener
     * @param <T>      generic event type
     * @param <F>      payload type
     */
    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter,
            Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter,
            EventPriority priority, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter,
            EventPriority priority, boolean receiveCanceled, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter,
            EventPriority priority, boolean receiveCanceled, Class<T> eventClass,
            Consumer<T> consumer);

    /**
     * Alpha.2 catch-all listener; still supported as an extension.
     *
     * @param consumer listener receiving every event
     */
    default void addGenericListener(Consumer<Object> consumer) {
        addListener(EventPriority.NORMAL, false, Event.class, event -> consumer.accept(event));
    }

    /**
     * Removes every listener previously registered by {@code register(target)}.
     *
     * @param target the object to unregister
     */
    void unregister(Object target);

    /**
     * Posts an event to all matching listeners in priority order.
     *
     * @param event the event instance
     * @return true when the event ended canceled
     */
    boolean post(Event event);

    /**
     * Posts an event with an invocation dispatcher.
     *
     * @param event      the event instance
     * @param dispatcher optional dispatch wrapper
     * @return true when the event ended canceled
     */
    default boolean post(Event event, IEventBusInvokeDispatcher dispatcher) {
        return post(event);
    }

    /**
     * Fires an event and returns it.
     *
     * @param event event instance
     * @param <T>   event type
     * @return the same event
     */
    default <T extends Event> T fire(T event) {
        post(event);
        return event;
    }

    default <T extends Event> T fire(T event, IEventBusInvokeDispatcher dispatcher) {
        post(event, dispatcher);
        return event;
    }

    void shutdown();

    void start();
}