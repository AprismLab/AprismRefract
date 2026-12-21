package forgelive;

import java.util.logging.Logger;

import com.aprism.api.networking.NetworkDirection;
import com.aprism.loader.hostinterop.AdapterReport;
import com.aprism.refract.forge.ForgeCoverageBridge;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Live Forge-Support probe mod for v26.10-Alpha.2. Uses only the extension's
 * Forge shim surface (no official Minecraft classes), so it runs on genuine
 * obfuscated Minecraft 1.21.4 through the Aprism agent and exercises
 * @Mod discovery, lifecycle events, DeferredRegister, priority/cancel bus,
 * command window, payload delivery and config persistence.
 */
@Mod("forgelive")
public final class ForgeLiveMod {

    private static final Logger LOG = Logger.getLogger("ForgeLive");

    public static final DeferredRegister<Object> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "forgelive");
    public static final RegistryObject<String> PROBE_ITEM =
            ITEMS.register("probe_item", () -> "forgelive-item-handle");
    public static final DeferredRegister<Object> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "forgelive");
    public static final RegistryObject<String> PROBE_BLOCK =
            BLOCKS.register("probe_block", () -> "forgelive-block-handle");

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue CONFIG_ENABLED;
    public static final ForgeConfigSpec.IntValue CONFIG_COUNT;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Forge live probe config").push("probe");
        CONFIG_ENABLED = builder.define("enabled", true);
        CONFIG_COUNT = builder.defineInRange("count", 3, 1, 10);
        builder.pop();
        SPEC = builder.build();
    }

    public static final class ForgeProbeEvent extends Event {
        public ForgeProbeEvent() {
            setCancelable(true);
        }
    }

    private volatile boolean probeNormalRan;
    private volatile boolean probeReceiveCanceledRan;
    private volatile boolean payloadReceived;
    private boolean payloadChannelRegistered;

    public ForgeLiveMod(IEventBus modBus, ModContainer modContainer) {
        log("constructor enter modId=" + modContainer.getModId()
                + " bus=" + modBus.getClass().getName());
        log("legacyContextBusMatches="
                + (FMLJavaModLoadingContext.get().getModEventBus() == modBus));

        ITEMS.register(modBus);
        BLOCKS.register(modBus);

        modContainer.registerConfig(ModConfig.Type.COMMON, SPEC,
                "forgelive-common.toml");
        log("config registered=" + SPEC.isLoaded()
                + " values=" + SPEC.getValues().size()
                + " file=" + SPEC.getConfig().getFullFilePath());

        AdapterReport payload = ForgeCoverageBridge.registerPayloadChannel(
                "forgelive:sync", "Forge live probe payload",
                (packet, direction) -> {
                    payloadReceived = true;
                    log("payload received len=" + packet.payloadLength()
                            + " dir=" + direction);
                });
        payloadChannelRegistered = payload.clean();
        log("payload channel registered=" + payloadChannelRegistered
                + " accepted=" + payload.acceptedIds()
                + " refusals=" + payload.refusals());

        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,
                ForgeProbeEvent.class, event -> {
                    log("probeEvent HIGHEST cancelling");
                    event.setCanceled(true);
                });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL,
                ForgeProbeEvent.class, event -> {
                    probeNormalRan = true;
                    log("probeEvent NORMAL_SHOULD_NOT_RUN");
                });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, true,
                ForgeProbeEvent.class, event -> {
                    probeReceiveCanceledRan = true;
                    log("probeEvent LOW receiveCanceled canceled=" + event.isCanceled());
                });
        MinecraftForge.EVENT_BUS.addListener(RegisterCommandsEvent.class,
                this::onRegisterCommands);
        log("constructor exit");
    }

    private static void log(String message) {
        LOG.info("[ForgeLive] " + message);
        System.out.println("[ForgeLive] " + message);
    }

    @SubscribeEvent
    public void onRegister(RegisterEvent event) {
        log("event RegisterEvent");
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onCommonSetup(FMLCommonSetupEvent event) {
        log("event FMLCommonSetupEvent");
        event.enqueueWork(() -> {
            log("FMLCommonSetupEvent.enqueueWork ran");
            log("deferred item present=" + PROBE_ITEM.isPresent()
                    + " value=" + (PROBE_ITEM.isPresent() ? PROBE_ITEM.get() : "<absent>")
                    + " | block present=" + PROBE_BLOCK.isPresent()
                    + " value=" + (PROBE_BLOCK.isPresent() ? PROBE_BLOCK.get() : "<absent>"));
            log("config loaded enabled=" + CONFIG_ENABLED.get()
                    + " count=" + CONFIG_COUNT.get());
            CONFIG_COUNT.set(7);
            SPEC.save();
            log("config saved count=" + CONFIG_COUNT.get()
                    + " file=" + SPEC.getConfig().getFullFilePath());
            boolean canceled = MinecraftForge.EVENT_BUS.post(new ForgeProbeEvent());
            log("eventBus post canceled=" + canceled
                    + " normalRan=" + probeNormalRan
                    + " receiveCanceledRan=" + probeReceiveCanceledRan);
            boolean sent = ForgeCoverageBridge.sendPayload("forgelive:sync",
                    new byte[] {1, 2, 3}, NetworkDirection.CLIENT_TO_SERVER);
            boolean delivered = ForgeCoverageBridge.deliverPayload("forgelive:sync",
                    new byte[] {1, 2, 3}, NetworkDirection.CLIENT_TO_SERVER);
            log("payload sendResult=" + sent + " deliverCall=" + delivered
                    + " received=" + payloadReceived);
        });
    }

    @SubscribeEvent
    public void onEnqueue(InterModEnqueueEvent event) {
        log("event InterModEnqueueEvent");
    }

    @SubscribeEvent
    public void onProcess(InterModProcessEvent event) {
        log("event InterModProcessEvent");
    }

    @SubscribeEvent
    public void onClientSetup(FMLClientSetupEvent event) {
        log("event FMLClientSetupEvent");
    }

    @SubscribeEvent
    public void onLoadComplete(FMLLoadCompleteEvent event) {
        log("event FMLLoadCompleteEvent");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        AdapterReport report = event.register("forgelivecmd",
                "Forge live probe command", new Object());
        log("command event RegisterCommandsEvent accepted=" + report.clean()
                + " acceptedIds=" + report.acceptedIds()
                + " refusals=" + report.refusals());
    }
}