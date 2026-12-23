package com.aprism.refract.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Unit proof for ForgeEventBus priority ordering, cancellation semantics,
 * receiveCanceled filtering and unregister (v26.10-Alpha.2).
 *
 * @author AprismLab@StarsailsClover
 */
class ForgeEventBusTest {

    public static class ProbeEvent extends Event {
        public ProbeEvent() {
            setCancelable(true);
        }
    }

    public static class UncancellableEvent extends Event {
    }

    static final class AnnotationListener {
        final List<String> seen = new ArrayList<>();

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void lowest(ProbeEvent event) {
            seen.add("lowest");
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void highest(ProbeEvent event) {
            seen.add("highest");
        }

        @SubscribeEvent
        public void normal(ProbeEvent event) {
            seen.add("normal");
        }
    }

    static final class StaticListener {
        static final List<String> seen = new ArrayList<>();

        @SubscribeEvent
        public static void onStatic(ProbeEvent event) {
            seen.add("static");
        }

        @SubscribeEvent
        public void ignoredInstanceMethod(ProbeEvent event) {
            seen.add("instance");
        }
    }

    @Test
    void classTargetRegistersOnlyStaticSubscribeEventMethodsAndUnregisters() {
        StaticListener.seen.clear();
        ForgeEventBus bus = new ForgeEventBus();
        bus.register(StaticListener.class);
        bus.register(StaticListener.class); // idempotent per class target
        assertFalse(bus.post(new ProbeEvent()));
        assertEquals(List.of("static"), StaticListener.seen);

        bus.unregister(StaticListener.class);
        bus.post(new ProbeEvent());
        assertEquals(List.of("static"), StaticListener.seen);
    }

    @Test
    void listenersRunInPriorityOrderAndRegistrationOrderWithinPriority() {
        ForgeEventBus bus = new ForgeEventBus();
        List<String> order = new ArrayList<>();
        bus.addListener(EventPriority.LOW, ProbeEvent.class, e -> order.add("low-1"));
        bus.addListener(EventPriority.HIGHEST, ProbeEvent.class, e -> order.add("highest"));
        bus.addListener(EventPriority.NORMAL, ProbeEvent.class, e -> order.add("normal"));
        bus.addListener(EventPriority.LOW, ProbeEvent.class, e -> order.add("low-2"));
        bus.addListener(EventPriority.HIGH, ProbeEvent.class, e -> order.add("high"));
        bus.addListener(EventPriority.LOWEST, ProbeEvent.class, e -> order.add("lowest"));

        assertFalse(bus.post(new ProbeEvent()));
        assertEquals(List.of("highest", "high", "normal", "low-1", "low-2", "lowest"), order);
    }

    @Test
    void cancellationSkipsLaterNormalListenersButReachesReceiveCanceled() {
        ForgeEventBus bus = new ForgeEventBus();
        List<String> order = new ArrayList<>();
        bus.addListener(EventPriority.HIGHEST, ProbeEvent.class, e -> {
            order.add("first");
            e.setCanceled(true);
        });
        bus.addListener(EventPriority.HIGH, ProbeEvent.class, e -> order.add("skipped-normal"));
        bus.addListener(EventPriority.HIGH, true, ProbeEvent.class,
                e -> order.add("high-receive"));
        bus.addListener(EventPriority.LOWEST, true, ProbeEvent.class, e -> {
            order.add("lowest-receive:" + e.isCanceled());
        });

        boolean canceled = bus.post(new ProbeEvent());
        assertTrue(canceled);
        assertEquals(List.of("first", "high-receive", "lowest-receive:true"), order);
    }

    @Test
    void samePriorityListenersAlsoRespectCancellation() {
        ForgeEventBus bus = new ForgeEventBus();
        List<String> order = new ArrayList<>();
        bus.addListener(EventPriority.NORMAL, ProbeEvent.class, e -> {
            order.add("first");
            e.setCanceled(true);
        });
        bus.addListener(EventPriority.NORMAL, ProbeEvent.class, e -> order.add("same-skipped"));
        assertTrue(bus.post(new ProbeEvent()));
        assertEquals(List.of("first"), order);
    }

    @Test
    void officialConsumerOverloadsResolveEventTypeAndTrackPhase() {
        ForgeEventBus bus = new ForgeEventBus();
        officialSeen.clear();
        bus.addListener(this::onConsumerDefault);
        bus.addListener(EventPriority.LOWEST, ProbeEvent.class,
                e -> officialSeen.add("lowest:" + e.getPhase()));
        bus.addListener(EventPriority.MONITOR, this::onConsumerMonitor);

        assertFalse(bus.post(new ProbeEvent()));
        assertEquals(List.of("consumer-default:NORMAL", "lowest:LOWEST",
                "monitor:MONITOR"), officialSeen);
    }

    @Test
    void officialConsumerReceiveCanceledOverloadRunsOnCanceledEvent() {
        ForgeEventBus bus = new ForgeEventBus();
        officialSeen.clear();
        bus.addListener(EventPriority.HIGHEST, ProbeEvent.class, e -> e.setCanceled(true));
        bus.addListener(EventPriority.LOW, true, this::onConsumerMonitor);

        assertTrue(bus.post(new ProbeEvent()));
        assertEquals(List.of("monitor:LOW"), officialSeen);
    }

    private final List<String> officialSeen = new ArrayList<>();

    private void onConsumerDefault(ProbeEvent event) {
        officialSeen.add("consumer-default:" + event.getPhase());
    }

    private void onConsumerMonitor(ProbeEvent event) {
        officialSeen.add("monitor:" + event.getPhase());
    }

    @Test
    void annotationRegistrationAndUnregisterWork() {
        ForgeEventBus bus = new ForgeEventBus();
        AnnotationListener listener = new AnnotationListener();
        bus.register(listener);
        bus.register(listener);
        assertEquals(3, bus.listenerCount());
        bus.post(new ProbeEvent());
        assertEquals(List.of("highest", "normal", "lowest"), listener.seen);

        bus.unregister(listener);
        listener.seen.clear();
        bus.post(new ProbeEvent());
        assertTrue(listener.seen.isEmpty());
        assertEquals(0, bus.listenerCount());
    }

    @Test
    void uncancellableEventRejectsCancellation() {
        ForgeEventBus bus = new ForgeEventBus();
        bus.addListener(UncancellableEvent.class, e -> e.setCanceled(true));
        assertThrows(RuntimeException.class, () -> bus.post(new UncancellableEvent()));
    }
}