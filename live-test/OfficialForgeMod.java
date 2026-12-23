package officialforge;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Official Forge 1.21.4 binary probe for v26.10-Alpha.3. This source is
 * compiled ONLY against official Forge 54.1.6 API/eventbus jars (never
 * against Aprism's net.minecraftforge.* shim). It exercises official
 * FMLJavaModLoadingContext constructor injection, Consumer-only addListener
 * overloads, post(Event), Event#getPhase, @SubscribeEvent registration and
 * ParallelDispatchEvent#enqueueWork returning CompletableFuture.
 */
@Mod("officialforge")
public class OfficialForgeMod {
    private static final AtomicInteger setups = new AtomicInteger();
    private final IEventBus modBus;

    public static final class ProbeEvent extends Event {
        public String note = "unset";
    }

    public OfficialForgeMod(FMLJavaModLoadingContext context) {
        this.modBus = context.getModEventBus();
        System.out.println("[officialforge] ctor param=FMLJavaModLoadingContext bus=" + modBus);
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

    @SubscribeEvent
    public void onSubscribe(FMLCommonSetupEvent event) {
        setups.incrementAndGet();
        System.out.println("[officialforge] @SubscribeEvent FMLCommonSetupEvent count=" + setups.get()
                + " phase=" + event.getPhase());
    }

    private void onSetupDefault(FMLCommonSetupEvent event) {
        System.out.println("[officialforge] addListener(Consumer) setup phase=" + event.getPhase());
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