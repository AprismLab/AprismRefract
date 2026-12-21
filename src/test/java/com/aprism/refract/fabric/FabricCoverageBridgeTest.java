package com.aprism.refract.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aprism.api.AprismEvent;
import com.aprism.api.AprismEventListener;
import com.aprism.api.AprismRegistry;
import com.aprism.api.EventPriority;
import com.aprism.api.ExtensionContainer;
import com.aprism.api.ExtensionType;
import com.aprism.api.gameevent.GameTickEvent;
import com.aprism.api.networking.NetworkDirection;
import com.aprism.api.networking.NetworkPacket;
import com.aprism.api.networking.NetworkTransport;
import com.aprism.api.registry.ResourceKey;
import com.aprism.api.resourcereload.ResourceReloadListener;
import com.aprism.loader.AprismEventBusImpl;
import com.aprism.loader.ExtensionContextImpl;
import com.aprism.loader.ExtensionHostServices;
import com.aprism.loader.commands.CommandRegistrationImpl;
import com.aprism.loader.hostinterop.AdapterReport;
import com.aprism.loader.keybinding.KeyBindingRegistryImpl;
import com.aprism.loader.networking.NetworkingRegistry;
import com.aprism.loader.registry.GameRegistries;
import com.aprism.loader.resourcereload.ResourceReloadRegistryImpl;

class FabricCoverageBridgeTest {

    private CommandRegistrationImpl commands;
    private KeyBindingRegistryImpl keyBindings;
    private NetworkingRegistry networking;
    private ResourceReloadRegistryImpl resourceReload;
    private GameRegistries gameRegistries;
    private AprismEventBusImpl eventBus;

    @BeforeEach
    void setUp() {
        FabricCoverageBridge.reset();
        commands = new CommandRegistrationImpl();
        commands.openWindow();
        keyBindings = new KeyBindingRegistryImpl();
        keyBindings.openWindow();
        networking = new NetworkingRegistry();
        resourceReload = new ResourceReloadRegistryImpl();
        resourceReload.openWindow();
        gameRegistries = new GameRegistries();
        eventBus = new AprismEventBusImpl();
        FabricCoverageBridge.install(contextWithServices());
    }

    @AfterEach
    void tearDown() {
        FabricCoverageBridge.reset();
    }

    @Test
    void commandsAcceptDuplicateAndWindowClosedFailures() {
        AdapterReport first = FabricCoverageBridge.registerCommand(
                "ping", "respond pong", new Object());
        assertTrue(first.clean());
        assertEquals(List.of("ping"), first.acceptedIds());
        assertEquals(1, commands.registeredCommands().size());

        AdapterReport duplicate = FabricCoverageBridge.registerCommand(
                "ping", "duplicate", new Object());
        assertFalse(duplicate.clean());
        assertEquals(AdapterReport.Code.DUPLICATE_ID,
                duplicate.refusals().get(0).code());

        commands.freezeWindow();
        AdapterReport closed = FabricCoverageBridge.registerCommand(
                "late", "too late", new Object());
        assertEquals(AdapterReport.Code.SURFACE_CLOSED,
                closed.refusals().get(0).code());
    }

    @Test
    void keyBindingsAcceptDuplicateAndClosedWindowFailures() {
        AdapterReport ok = FabricCoverageBridge.registerKeyBinding(
                "key.demo.activate", "Demo", 75);
        assertTrue(ok.clean());
        assertEquals(1, keyBindings.registeredKeyBindings().size());
        assertEquals(75, keyBindings.registeredKeyBindings().get(0).defaultKeyCode());

        AdapterReport duplicate = FabricCoverageBridge.registerKeyBinding(
                "key.demo.activate", "Demo", 76);
        assertEquals(AdapterReport.Code.DUPLICATE_ID,
                duplicate.refusals().get(0).code());

        keyBindings.freezeWindow();
        AdapterReport closed = FabricCoverageBridge.registerKeyBinding(
                "key.demo.other", "Demo", 77);
        assertEquals(AdapterReport.Code.SURFACE_CLOSED,
                closed.refusals().get(0).code());
    }

    @Test
    void typedRegistriesLandItemsBlocksAndEntities() {
        assertTrue(FabricCoverageBridge.registerItem("demo", "ruby", 16).clean());
        assertTrue(FabricCoverageBridge.registerBlock(
                "demo", "ore", 3.0f, 3.0f, 4).clean());
        assertTrue(FabricCoverageBridge.registerEntity(
                "demo", "golem", "demo.Golem", true).clean());

        ResourceKey ruby = new ResourceKey("demo", "ruby");
        ResourceKey ore = new ResourceKey("demo", "ore");
        ResourceKey golem = new ResourceKey("demo", "golem");
        assertTrue(gameRegistries.items().contains(ruby));
        assertTrue(gameRegistries.blocks().contains(ore));
        assertTrue(gameRegistries.entities().contains(golem));
        assertEquals(16, gameRegistries.items().get(ruby).orElseThrow().maxStack());
        assertEquals(4, gameRegistries.blocks().get(ore).orElseThrow().luminance());

        AdapterReport duplicate = FabricCoverageBridge.registerItem("demo", "ruby", 32);
        assertEquals(AdapterReport.Code.DUPLICATE_ID,
                duplicate.refusals().get(0).code());
        AdapterReport invalid = FabricCoverageBridge.registerItem("Bad Namespace", "x", 1);
        assertEquals(AdapterReport.Code.HOST_REJECTED,
                invalid.refusals().get(0).code());
    }

    @Test
    void eventListenersDispatchInPriorityOrderAndUnregister() {
        List<String> order = new ArrayList<>();
        AprismEventListener<GameTickEvent> normal = e -> order.add("normal");
        AprismEventListener<GameTickEvent> highest = e -> order.add("highest");
        assertTrue(FabricCoverageBridge.registerEventListener(
                GameTickEvent.class, normal).clean());
        assertTrue(FabricCoverageBridge.registerEventListener(
                GameTickEvent.class, highest, EventPriority.HIGHEST).clean());

        FabricCoverageBridge.postEvent(new GameTickEvent(GameTickEvent.Stage.END, 1));
        assertEquals(List.of("highest", "normal"), order);

        FabricCoverageBridge.unregisterEventListener(GameTickEvent.class, normal);
        order.clear();
        FabricCoverageBridge.postEvent(new GameTickEvent(GameTickEvent.Stage.END, 2));
        assertEquals(List.of("highest"), order);
    }

    @Test
    void payloadChannelsSendDeliverAndRefuseDuplicates() {
        List<NetworkPacket> sent = new ArrayList<>();
        networking.attachTransport(new NetworkTransport() {
            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public boolean send(NetworkPacket packet, NetworkDirection direction) {
                sent.add(packet);
                return true;
            }

            @Override
            public void deliver(NetworkPacket packet, NetworkDirection direction) {
                networking.deliver(packet, direction);
            }
        });

        List<byte[]> received = new ArrayList<>();
        AdapterReport registered = FabricCoverageBridge.registerPayloadChannel(
                "demo:sync", "sync payload", (packet, direction) -> received.add(packet.payload()));
        assertTrue(registered.clean());
        assertTrue(networking.isChannelRegistered("demo:sync"));

        assertTrue(FabricCoverageBridge.sendPayload(
                "demo:sync", new byte[] {1, 2, 3}, NetworkDirection.CLIENT_TO_SERVER));
        assertEquals(1, sent.size());
        assertEquals(3, sent.get(0).payloadLength());

        assertTrue(FabricCoverageBridge.deliverPayload(
                "demo:sync", new byte[] {9}, NetworkDirection.SERVER_TO_CLIENT));
        assertEquals(1, received.size());
        assertEquals(9, received.get(0)[0]);

        AdapterReport duplicate = FabricCoverageBridge.registerPayloadChannel(
                "demo:sync", "again", null);
        assertEquals(AdapterReport.Code.DUPLICATE_ID,
                duplicate.refusals().get(0).code());
        assertFalse(FabricCoverageBridge.sendPayload(
                "demo:missing", new byte[0], NetworkDirection.CLIENT_TO_SERVER));
    }

    @Test
    void resourceReloadIsFailSafeAndWindowGated() {
        AtomicInteger calls = new AtomicInteger();
        ResourceReloadListener throwing = () -> {
            calls.incrementAndGet();
            throw new RuntimeException("boom");
        };
        ResourceReloadListener second = calls::incrementAndGet;

        assertTrue(FabricCoverageBridge.registerResourceReloadListener(throwing).clean());
        assertTrue(FabricCoverageBridge.registerResourceReloadListener(second).clean());
        AdapterReport duplicate =
                FabricCoverageBridge.registerResourceReloadListener(throwing);
        assertEquals(AdapterReport.Code.DUPLICATE_ID,
                duplicate.refusals().get(0).code());

        assertTrue(FabricCoverageBridge.fireResourceReload());
        assertEquals(2, calls.get());

        resourceReload.freezeWindow();
        AdapterReport late = FabricCoverageBridge.registerResourceReloadListener(() -> { });
        assertEquals(AdapterReport.Code.SURFACE_CLOSED,
                late.refusals().get(0).code());
    }

    @Test
    void missingHostServicesFailClosedWithCapabilityUnavailable() {
        FabricCoverageBridge.install(contextWithoutServices());
        AdapterReport command = FabricCoverageBridge.registerCommand(
                "x", "x", new Object());
        assertEquals(AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                command.refusals().get(0).code());
        AdapterReport key = FabricCoverageBridge.registerKeyBinding("key.x", "X", 1);
        assertEquals(AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                key.refusals().get(0).code());
        AdapterReport item = FabricCoverageBridge.registerItem("demo", "x", 1);
        assertEquals(AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                item.refusals().get(0).code());
        AdapterReport reload =
                FabricCoverageBridge.registerResourceReloadListener(() -> { });
        assertEquals(AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                reload.refusals().get(0).code());
        assertFalse(FabricCoverageBridge.fireResourceReload());
        assertFalse(FabricCoverageBridge.sendPayload(
                "demo:x", new byte[0], NetworkDirection.CLIENT_TO_SERVER));
    }

    private ExtensionContextImpl contextWithServices() {
        ExtensionHostServices services = new ExtensionHostServices(
                commands, keyBindings, networking, resourceReload,
                gameRegistries.items(), gameRegistries.blocks(),
                gameRegistries.entities());
        return new ExtensionContextImpl(container(), eventBus, simpleRegistry(),
                (k, f) -> { }, a -> { }, r -> { }, n -> { }, services);
    }

    private ExtensionContextImpl contextWithoutServices() {
        return new ExtensionContextImpl(container(), eventBus, simpleRegistry(),
                (k, f) -> { }, a -> { }, r -> { }, n -> { });
    }

    private static ExtensionContainer container() {
        return new ExtensionContainer() {
            @Override
            public String getExtensionId() {
                return "fabric-support";
            }

            @Override
            public ExtensionType getType() {
                return ExtensionType.LOADER_SUPPORT;
            }

            @Override
            public Path getSourcePath() {
                return Path.of("test.aep");
            }

            @Override
            public Object getInstance() {
                return null;
            }

            @Override
            public <T> Optional<T> getInstance(Class<T> type) {
                return Optional.empty();
            }
        };
    }

    private static AprismRegistry simpleRegistry() {
        Map<String, Map<String, Object>> entries = new ConcurrentHashMap<>();
        return new AprismRegistry() {
            @Override
            public <T> T register(String namespace, String name, T entry) {
                entries.computeIfAbsent(namespace, k -> new ConcurrentHashMap<>())
                        .put(name, entry);
                return entry;
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<T> get(String namespace, String name) {
                Map<String, Object> bucket = entries.get(namespace);
                return bucket == null ? Optional.empty()
                        : Optional.ofNullable((T) bucket.get(name));
            }

            @Override
            public Set<String> getNamespaces() {
                return Set.copyOf(entries.keySet());
            }
        };
    }
}