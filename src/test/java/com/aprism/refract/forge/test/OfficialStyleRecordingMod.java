package com.aprism.refract.forge.test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Test fixture using official Forge 1.21.4's injectable constructor signature
 * {@code (FMLJavaModLoadingContext)} and Consumer-only listener overloads
 * (v26.10-Alpha.3).
 *
 * @author AprismLab@StarsailsClover
 */
@Mod("officialstyle")
public final class OfficialStyleRecordingMod {

    private final IEventBus injectedBus;
    private final boolean legacyContextMatches;
    private final AtomicBoolean consumerRan = new AtomicBoolean();
    private final AtomicBoolean annotatedRan = new AtomicBoolean();
    private final AtomicBoolean enqueueRan = new AtomicBoolean();
    private volatile String phaseSeen;

    public OfficialStyleRecordingMod(FMLJavaModLoadingContext context) {
        this.injectedBus = context.getModEventBus();
        this.legacyContextMatches =
                FMLJavaModLoadingContext.get().getModEventBus() == injectedBus;
        injectedBus.addListener(this::onSetup);
    }

    private void onSetup(FMLCommonSetupEvent event) {
        consumerRan.set(true);
        phaseSeen = event.getPhase() == null ? null : event.getPhase().name();
        CompletableFuture<Void> future = event.enqueueWork(
                () -> enqueueRan.set(true));
        if (!future.isDone()) {
            throw new IllegalStateException("enqueueWork did not complete synchronously");
        }
    }

    @SubscribeEvent
    public void onAnnotated(FMLCommonSetupEvent event) {
        annotatedRan.set(true);
    }

    public IEventBus getInjectedBus() {
        return injectedBus;
    }

    public boolean isLegacyContextMatches() {
        return legacyContextMatches;
    }

    public boolean isConsumerRan() {
        return consumerRan.get();
    }

    public boolean isAnnotatedRan() {
        return annotatedRan.get();
    }

    public boolean isEnqueueRan() {
        return enqueueRan.get();
    }

    public String getPhaseSeen() {
        return phaseSeen;
    }
}