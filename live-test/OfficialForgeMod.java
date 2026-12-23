package officialforge;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Official Forge 1.21.4 binary probe for v26.10-Alpha.4. This source is
 * compiled ONLY against official Forge 54.1.6 API/eventbus jars (plus the real
 * Minecraft 1.21.4 srg jar at compile time so javac can resolve official
 * overload signatures; the produced bytecode must contain no non-Forge
 * {@code net/minecraft/*} references). It exercises official
 * FMLJavaModLoadingContext constructor injection, Consumer-only addListener
 * overloads, post(Event), Event#getPhase, @SubscribeEvent registration,
 * ParallelDispatchEvent#enqueueWork returning CompletableFuture, and raw
 * official {@code DeferredRegister}/{@code RegistryObject}/{@code ForgeRegistries}
 * content registration descriptors.
 */
@Mod("officialforge")
public class OfficialForgeMod {
    private static final AtomicInteger setups = new AtomicInteger();
    private static final AtomicBoolean ifPresentSeen = new AtomicBoolean();

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static final DeferredRegister<Object> ITEMS = DeferredRegister.create(
            (IForgeRegistry) ForgeRegistries.ITEMS, "officialforge");
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static final DeferredRegister<Object> BLOCKS = DeferredRegister.create(
            (IForgeRegistry) ForgeRegistries.BLOCKS, "officialforge");
    private static final RegistryObject<Object> PROBE_ITEM =
            ITEMS.register("probe_item", () -> "officialforge-item-token");
    private static final RegistryObject<Object> PROBE_BLOCK =
            BLOCKS.register("probe_block", () -> "officialforge-block-token");

    private final IEventBus modBus;

    public static final class ProbeEvent extends Event {
        public String note = "unset";
    }

    public OfficialForgeMod(FMLJavaModLoadingContext context) {
        this.modBus = context.getModEventBus();
        System.out.println("[officialforge] ctor param=FMLJavaModLoadingContext bus=" + modBus);
        System.out.println("[officialforge] content queued entries=" + ITEMS.getEntries().size()
                + " itemPresent=" + PROBE_ITEM.isPresent()
                + " itemOrElse=" + PROBE_ITEM.orElse("fallback")
                + " itemOrElseGet=" + PROBE_ITEM.orElseGet(() -> "fallback-get")
                + " getThrewBeforeRegister=" + getterThrew());
        this.modBus.addListener(this::onRegister);
        ITEMS.register(this.modBus);
        BLOCKS.register(this.modBus);
        this.modBus.addListener(this::onSetupDefault);
        this.modBus.addListener(EventPriority.HIGH, this::onSetupHigh);
        this.modBus.addListener(EventPriority.LOW, true, this::onSetupLow);
        this.modBus.register(this);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, ProbeEvent.class, e -> {
            e.note = "global-consumer";
            System.out.println("[officialforge] global ProbeEvent listener note=" + e.note);
        });
        MinecraftForge.EVENT_BUS.post(new ProbeEvent());
        System.out.println("[officialforge] post-custom-event done");
    }

    private static boolean getterThrew() {
        try {
            PROBE_ITEM.get();
            return false;
        } catch (NullPointerException expected) {
            return true;
        }
    }

    private void onRegister(RegisterEvent event) {
        System.out.println("[officialforge] content RegisterEvent preFlush itemPresent="
                + PROBE_ITEM.isPresent()
                + " itemOrElse=" + PROBE_ITEM.orElse("pre-fallback")
                + " entries=" + ITEMS.getEntries().size());
    }

    @SubscribeEvent
    public void onSubscribe(FMLCommonSetupEvent event) {
        setups.incrementAndGet();
        System.out.println("[officialforge] @SubscribeEvent FMLCommonSetupEvent count=" + setups.get()
                + " phase=" + event.getPhase());
    }

    private void onSetupDefault(FMLCommonSetupEvent event) {
        PROBE_ITEM.ifPresent(value -> ifPresentSeen.set("officialforge-item-token".equals(value)));
        System.out.println("[officialforge] addListener(Consumer) setup phase=" + event.getPhase());
        System.out.println("[officialforge] content postFlush itemPresent=" + PROBE_ITEM.isPresent()
                + " item=" + PROBE_ITEM.get()
                + " blockPresent=" + PROBE_BLOCK.isPresent()
                + " block=" + PROBE_BLOCK.get()
                + " entries=" + ITEMS.getEntries().size()
                + " streamCount=" + PROBE_ITEM.stream().count()
                + " ifPresent=" + ifPresentSeen.get()
                + " filterMatch=" + PROBE_ITEM.filter(value -> "officialforge-item-token".equals(value)).isPresent()
                + " filterMiss=" + PROBE_ITEM.filter(value -> false).isPresent()
                + " mappedLength=" + PROBE_ITEM.map(value -> value.toString().length()).orElse(-1)
                + " flatMapped=" + PROBE_ITEM.flatMap(value -> java.util.Optional.of(
                        value.toString().toUpperCase(java.util.Locale.ROOT))).orElse("none")
                + " lazyMapped=" + PROBE_ITEM.lazyMap(value -> value + "-lazy").get()
                + " equalsEntry=" + PROBE_ITEM.equals(ITEMS.getEntries().iterator().next()));
        CompletableFuture<Void> cf = event.enqueueWork(() -> System.out.println(
                "[officialforge] enqueueWork ran on " + Thread.currentThread().getName()));
        System.out.println("[officialforge] enqueueWork futureDone=" + cf.isDone());
    }

    private void onSetupHigh(FMLCommonSetupEvent event) {
        System.out.println("[officialforge] HIGH listener setup phase=" + event.getPhase());
    }

    private void onSetupLow(FMLCommonSetupEvent event) {
        System.out.println("[officialforge] LOW receiveCanceled listener setup phase=" + event.getPhase());
    }
}