package com.aprism.refract.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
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
import org.junit.jupiter.api.io.TempDir;

import com.aprism.api.AprismRegistry;
import com.aprism.api.ExtensionContainer;
import com.aprism.api.ExtensionType;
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
import com.aprism.refract.forge.ForgeEventBusTest.ProbeEvent;
import com.aprism.refract.forge.test.OfficialContentRecordingMod;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Unit proof for the Forge coverage bridge and shims (v26.10-Alpha.2):
 * command window, DeferredRegister content into typed registries, payload
 * channels, resource reload and config value persistence.
 *
 * @author AprismLab@StarsailsClover
 */
class ForgeCoverageBridgeTest {

    private CommandRegistrationImpl commands;
    private NetworkingRegistry networking;
    private ResourceReloadRegistryImpl resourceReload;
    private GameRegistries gameRegistries;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        ForgeCoverageBridge.reset();
        commands = new CommandRegistrationImpl();
        commands.openWindow();
        networking = new NetworkingRegistry();
        resourceReload = new ResourceReloadRegistryImpl();
        resourceReload.openWindow();
        gameRegistries = new GameRegistries();
        ForgeCoverageBridge.install(contextWithServices());
    }

    @AfterEach
    void tearDown() {
        ForgeCoverageBridge.reset();
        System.clearProperty("aprism.configDir");
    }

    @Test
    void commandsAcceptDuplicateAndClosedWindowFailures() {
        AdapterReport first = ForgeCoverageBridge.registerCommand("ping", "pong", new Object());
        assertTrue(first.clean());
        assertEquals(List.of("ping"), first.acceptedIds());
        assertEquals(1, commands.registeredCommands().size());

        AdapterReport duplicate = ForgeCoverageBridge.registerCommand("ping", "again", new Object());
        assertEquals(AdapterReport.Code.DUPLICATE_ID, duplicate.refusals().get(0).code());

        commands.freezeWindow();
        AdapterReport closed = ForgeCoverageBridge.registerCommand("late", "late", new Object());
        assertEquals(AdapterReport.Code.SURFACE_CLOSED, closed.refusals().get(0).code());
    }

    @Test
    void deferredRegistersFlushOnRegisterEventIntoHostTypedRegistries() {
        DeferredRegister<Object> items = DeferredRegister.create(ForgeRegistries.ITEMS, "forgeprobe");
        RegistryObject<String> item = items.register("probe_item", () -> "probe-item-token");
        DeferredRegister<Object> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, "forgeprobe");
        RegistryObject<String> block = blocks.register("probe_block", () -> "probe-block-token");
        DeferredRegister<Object> entities = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "forgeprobe");
        RegistryObject<Object> entity = entities.register("probe_entity", () -> new Object());

        ForgeEventBus bus = new ForgeEventBus();
        items.register(bus);
        blocks.register(bus);
        entities.register(bus);
        assertFalse(item.isPresent());
        assertThrows(NullPointerException.class, item::get);

        bus.post(RegisterEvent.forRegistry(Registries.ITEM));
        assertTrue(item.isPresent());
        assertEquals("probe-item-token", item.get());
        assertFalse(block.isPresent());
        assertFalse(entity.isPresent());

        bus.post(RegisterEvent.forRegistry(Registries.BLOCK));
        assertTrue(block.isPresent());
        assertFalse(entity.isPresent());

        bus.post(RegisterEvent.forRegistry(Registries.ENTITY_TYPE));
        assertTrue(entity.isPresent());

        ResourceKey itemKey = new ResourceKey("forgeprobe", "probe_item");
        ResourceKey blockKey = new ResourceKey("forgeprobe", "probe_block");
        ResourceKey entityKey = new ResourceKey("forgeprobe", "probe_entity");
        assertTrue(gameRegistries.items().contains(itemKey));
        assertTrue(gameRegistries.blocks().contains(blockKey));
        assertTrue(gameRegistries.entities().contains(entityKey));
        assertEquals(64, gameRegistries.items().get(itemKey).orElseThrow().maxStack());
        assertEquals(6.0f, gameRegistries.blocks().get(blockKey).orElseThrow().resistance());
        assertTrue(gameRegistries.entities().get(entityKey).orElseThrow().factoryClass()
                .startsWith("java.lang.Object"));
    }

    @Test
    void officialStyleDeferredRegisterFlushesAndRegistryObjectHelpersMatchOfficialApi() {
        ForgeEventBus bus = new ForgeEventBus();
        OfficialContentRecordingMod mod = new OfficialContentRecordingMod(
                new FMLJavaModLoadingContext(null, bus));

        assertEquals(1, mod.getEntriesAfterQueue());
        assertTrue(mod.isGetterThrewBeforeFlush());
        assertTrue(mod.isStreamEmptyBeforeFlush());
        assertEquals(0L, mod.getStreamBeforeFlush());
        assertEquals("fallback", mod.getOrElseBeforeFlush());
        assertEquals("fallback-get", mod.getOrElseGetBeforeFlush());

        bus.post(RegisterEvent.forRegistry(Registries.ITEM));
        bus.post(RegisterEvent.forRegistry(Registries.BLOCK));
        bus.post(RegisterEvent.forRegistry(Registries.ENTITY_TYPE));
        assertEquals(3, mod.getRegisterEventCount());
        assertFalse(mod.isPreFlushPresent());
        assertEquals("pre-fallback", mod.getPreFlushOrElse());

        bus.post(new FMLCommonSetupEvent());
        assertTrue(mod.isPostFlushPresent());
        assertEquals("content-item-token", mod.getPostFlushValue());
        assertTrue(mod.isBlockPresent());
        assertEquals("content-block-token", mod.getBlockValue());
        assertTrue(mod.isIfPresentSeen());
        assertTrue(mod.isFilterMatchPresent());
        assertFalse(mod.isFilterMissPresent());
        assertEquals("content-item-token".length(), mod.getMappedLength());
        assertEquals("CONTENT-ITEM-TOKEN", mod.getFlatMapped());
        assertEquals("content-item-token-lazy", mod.getLazyMapped());
        assertEquals(1L, mod.getStreamCount());
        assertEquals(1, mod.getEntriesAfterFlush());
        assertTrue(mod.isEqualsEntry());
        assertTrue(mod.isHashCodeMatches());
        assertEquals("content-item-token", mod.getOrElseAfterFlush());
        assertEquals("content-item-token", mod.getOrElseGetAfterFlush());
        assertEquals("content-item-token", mod.getOrElseThrowAfterFlush());

        ResourceKey itemKey = new ResourceKey("officialcontent", "probe_item");
        ResourceKey blockKey = new ResourceKey("officialcontent", "probe_block");
        assertTrue(gameRegistries.items().contains(itemKey));
        assertTrue(gameRegistries.blocks().contains(blockKey));
        assertEquals(64, gameRegistries.items().get(itemKey).orElseThrow().maxStack());
        assertEquals(1.5f, gameRegistries.blocks().get(blockKey).orElseThrow().hardness());
        assertEquals(6.0f, gameRegistries.blocks().get(blockKey).orElseThrow().resistance());
    }

    @Test
    void mcTypedDeferredRegisterAndRegisterEventSurfaceBindIntoHostRegistries() {
        DeferredRegister<Item> items = DeferredRegister.create(
                Registries.ITEM, "keysurface");
        RegistryObject<Item> item = items.register("key_item", Item::new);

        ForgeEventBus bus = new ForgeEventBus();
        items.register(bus);
        bus.addListener(RegisterEvent.class, event -> {
            event.register(Registries.ITEM,
                    ResourceLocation.tryParse("keysurface:direct_item"),
                    Item::new);
            event.register(Registries.ITEM,
                    helper -> helper.register("helper_item", new Item()));
            event.register(Registries.ITEM,
                    helper -> helper.register(
                            ResourceLocation.tryParse("keysurface:loc_item"), new Item()));
        });

        ModLoadingContext.enter(new ModContainer("keysurface"), bus);
        try {
            RegisterEvent.postForSupportedRegistries(bus);
        } finally {
            ModLoadingContext.exit();
        }

        assertTrue(item.isPresent());
        assertEquals("keysurface:key_item", item.getId().toString());
        assertEquals("minecraft:item", item.getKey().registry().toString());
        assertEquals("keysurface:key_item", item.getKey().location().toString());
        for (String path : List.of("key_item", "direct_item", "helper_item", "loc_item")) {
            ResourceKey expected = new ResourceKey("keysurface", path);
            assertTrue(gameRegistries.items().contains(expected),
                    "missing bound item " + expected);
        }
    }

    @Test
    void registerEventCarriesRegistryMetadataAndMatchesOfficialKeySemantics() {
        RegisterEvent blockEvent = RegisterEvent.forRegistry(Registries.BLOCK);
        assertEquals(Registries.BLOCK, blockEvent.getRegistryKey());
        assertSame(ForgeRegistries.BLOCKS, blockEvent.getForgeRegistry());

        Registry<Object> dummyVanilla = new Registry<Object>() {
        };
        RegisterEvent event = new RegisterEvent(Registries.ITEM,
                ForgeRegistries.ITEMS, dummyVanilla);
        assertEquals(Registries.ITEM, event.getRegistryKey());
        assertSame(ForgeRegistries.ITEMS, event.getForgeRegistry());
        assertSame(dummyVanilla, event.getVanillaRegistry());
        assertEquals("RegisterEvent", event.toString());

        AtomicInteger wrongSupplier = new AtomicInteger();
        event.register(Registries.BLOCK,
                ResourceLocation.tryParse("meta:wrong_item"), () -> {
                    wrongSupplier.incrementAndGet();
                    return null;
                });
        AtomicInteger wrongHelper = new AtomicInteger();
        event.register(Registries.BLOCK, helper -> wrongHelper.incrementAndGet());
        assertEquals(0, wrongSupplier.get());
        assertEquals(0, wrongHelper.get());

        event.register(Registries.ITEM,
                ResourceLocation.tryParse("meta:direct_item"), Item::new);
        event.register(Registries.ITEM, helper -> helper.register(
                ResourceLocation.tryParse("meta:helper_item"), new Item()));
        assertTrue(gameRegistries.items().contains(
                new ResourceKey("meta", "direct_item")));
        assertTrue(gameRegistries.items().contains(
                new ResourceKey("meta", "helper_item")));
    }

    @Test
    void unsupportedTypedRegistryKindFailsClosed() {
        DeferredRegister<Object> register = DeferredRegister.create(
                ResourceLocation.tryParse("minecraft:creative_mode_tab"), "keysurface");
        RegistryObject<Object> entry = register.register("tab_entry", Object::new);
        ForgeEventBus bus = new ForgeEventBus();
        register.register(bus);
        RegisterEvent.postForSupportedRegistries(bus);
        assertFalse(entry.isPresent());
        assertEquals("keysurface:tab_entry", entry.getId().toString());
        assertThrows(IllegalStateException.class, entry::getKey);
    }

    @Test
    void typedRegistryFailuresAreReported() {
        assertTrue(ForgeCoverageBridge.registerItem("demo", "ruby", 16).clean());
        AdapterReport duplicate = ForgeCoverageBridge.registerItem("demo", "ruby", 32);
        assertEquals(AdapterReport.Code.DUPLICATE_ID, duplicate.refusals().get(0).code());
        AdapterReport invalid = ForgeCoverageBridge.registerItem("Bad Namespace", "x", 1);
        assertEquals(AdapterReport.Code.HOST_REJECTED, invalid.refusals().get(0).code());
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
        AdapterReport registered = ForgeCoverageBridge.registerPayloadChannel(
                "forgeprobe:sync", "sync payload",
                (packet, direction) -> received.add(packet.payload()));
        assertTrue(registered.clean());
        assertTrue(networking.isChannelRegistered("forgeprobe:sync"));
        assertTrue(ForgeCoverageBridge.sendPayload(
                "forgeprobe:sync", new byte[] {1, 2, 3}, NetworkDirection.CLIENT_TO_SERVER));
        assertEquals(1, sent.size());
        assertEquals(3, sent.get(0).payloadLength());
        assertTrue(ForgeCoverageBridge.deliverPayload(
                "forgeprobe:sync", new byte[] {9}, NetworkDirection.SERVER_TO_CLIENT));
        assertEquals(1, received.size());
        assertEquals(9, received.get(0)[0]);

        AdapterReport duplicate = ForgeCoverageBridge.registerPayloadChannel(
                "forgeprobe:sync", "again", null);
        assertEquals(AdapterReport.Code.DUPLICATE_ID, duplicate.refusals().get(0).code());
        assertFalse(ForgeCoverageBridge.sendPayload(
                "forgeprobe:missing", new byte[0], NetworkDirection.CLIENT_TO_SERVER));
    }

    @Test
    void resourceReloadIsFailSafeAndWindowGated() {
        AtomicInteger calls = new AtomicInteger();
        ResourceReloadListener throwing = () -> {
            calls.incrementAndGet();
            throw new RuntimeException("boom");
        };
        ResourceReloadListener second = calls::incrementAndGet;
        assertTrue(ForgeCoverageBridge.registerResourceReloadListener(throwing).clean());
        assertTrue(ForgeCoverageBridge.registerResourceReloadListener(second).clean());
        assertTrue(ForgeCoverageBridge.fireResourceReload());
        assertEquals(2, calls.get());

        resourceReload.freezeWindow();
        AdapterReport late = ForgeCoverageBridge.registerResourceReloadListener(() -> { });
        assertEquals(AdapterReport.Code.SURFACE_CLOSED, late.refusals().get(0).code());
    }

    @Test
    void configValuesLoadSaveAndRoundTripOnDisk() {
        System.setProperty("aprism.configDir", tempDir.toString());
        ForgeConfigSpec spec = spec();
        assertThrows(IllegalStateException.class, spec::save);

        AdapterReport report = ForgeCoverageBridge.registerConfig(
                new ModConfig("forgeprobe", ModConfig.Type.COMMON,
                        "forgeprobe-common.toml", spec));
        assertTrue(report.clean());
        assertTrue(spec.isLoaded());
        assertEquals(1, ForgeCoverageBridge.registeredConfigs().size());
        ForgeConfigSpec.BooleanValue enabled = (ForgeConfigSpec.BooleanValue) spec.getValues().get(0);
        ForgeConfigSpec.IntValue count = (ForgeConfigSpec.IntValue) spec.getValues().get(1);
        assertTrue(enabled.get());
        assertEquals(3, count.get());
        assertThrows(IllegalArgumentException.class, () -> count.set(99));

        enabled.set(false);
        count.set(7);
        spec.save();
        Path file = tempDir.resolve("forgeprobe-common.toml");
        assertTrue(Files.isRegularFile(file));

        AdapterReport duplicate = ForgeCoverageBridge.registerConfig(
                new ModConfig("forgeprobe", ModConfig.Type.COMMON,
                        "forgeprobe-common.toml", spec));
        assertEquals(AdapterReport.Code.DUPLICATE_ID, duplicate.refusals().get(0).code());

        ForgeConfigSpec reloaded = spec();
        ModConfig reloadedConfig = new ModConfig("forgeprobe", ModConfig.Type.COMMON,
                "forgeprobe-common.toml", reloaded);
        reloaded.attach(reloadedConfig);
        assertEquals(2, reloadedConfig.loadFromDisk());
        ForgeConfigSpec.BooleanValue enabled2 =
                (ForgeConfigSpec.BooleanValue) reloaded.getValues().get(0);
        ForgeConfigSpec.IntValue count2 =
                (ForgeConfigSpec.IntValue) reloaded.getValues().get(1);
        assertFalse(enabled2.get());
        assertEquals(7, count2.get());
    }

    @Test
    void missingHostServicesFailClosedWithCapabilityUnavailable() {
        ForgeCoverageBridge.install(contextWithoutServices());
        AdapterReport command = ForgeCoverageBridge.registerCommand("x", "x", new Object());
        assertEquals(AdapterReport.Code.CAPABILITY_UNAVAILABLE, command.refusals().get(0).code());
        AdapterReport item = ForgeCoverageBridge.registerItem("demo", "x", 1);
        assertEquals(AdapterReport.Code.CAPABILITY_UNAVAILABLE, item.refusals().get(0).code());
        AdapterReport reload = ForgeCoverageBridge.registerResourceReloadListener(() -> { });
        assertEquals(AdapterReport.Code.CAPABILITY_UNAVAILABLE, reload.refusals().get(0).code());
        assertFalse(ForgeCoverageBridge.sendPayload(
                "demo:x", new byte[0], NetworkDirection.CLIENT_TO_SERVER));
    }

    private static ForgeConfigSpec spec() {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("probe config").push("probe");
        builder.define("enabled", true);
        builder.defineInRange("count", 3, 1, 10);
        builder.pop();
        return builder.build();
    }

    private ExtensionContextImpl contextWithServices() {
        ExtensionHostServices services = new ExtensionHostServices(
                commands, new KeyBindingRegistryImpl(), networking, resourceReload,
                gameRegistries.items(), gameRegistries.blocks(),
                gameRegistries.entities());
        return new ExtensionContextImpl(container(), new AprismEventBusImpl(), simpleRegistry(),
                (k, f) -> { }, a -> { }, r -> { }, n -> { }, services);
    }

    private ExtensionContextImpl contextWithoutServices() {
        return new ExtensionContextImpl(container(), new AprismEventBusImpl(), simpleRegistry(),
                (k, f) -> { }, a -> { }, r -> { }, n -> { });
    }

    private static ExtensionContainer container() {
        return new ExtensionContainer() {
            @Override
            public String getExtensionId() {
                return "forge-support";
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