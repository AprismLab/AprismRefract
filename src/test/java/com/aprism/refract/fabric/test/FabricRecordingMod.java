package com.aprism.refract.fabric.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.api.ModInitializer;

//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
/**
 * Test fixture Fabric mod implementing the Fabric entrypoint interfaces (via
 * the branch-bundled shim). Records every Fabric-convention entrypoint
 * callback it receives so tests can assert the extracted handler invoked the
 * right methods.
 *
 * @author BlockConnect@StarsailsClover
 */
public final class FabricRecordingMod implements ModInitializer, ClientModInitializer,
        DedicatedServerModInitializer {

    private static final List<String> GLOBAL_CALLS = Collections.synchronizedList(new ArrayList<>());
    private static final AtomicInteger CONSTRUCTORS = new AtomicInteger();

    public FabricRecordingMod() {
        CONSTRUCTORS.incrementAndGet();
    }

    /**
     * Resets the global call log.
     */
    public static void resetGlobal() {
        GLOBAL_CALLS.clear();
        CONSTRUCTORS.set(0);
    }

    public static int constructorCount() {
        return CONSTRUCTORS.get();
    }

    /**
     * @return the global call log
     */
    public static List<String> getGlobalCalls() {
        return List.copyOf(GLOBAL_CALLS);
    }

    //GitHub@NDBlockConnect | BlockConnect@StarsailsClover

    @Override
    public void onInitialize() {
        GLOBAL_CALLS.add("main");
    }

    @Override
    public void onInitializeClient() {
        GLOBAL_CALLS.add("client");
    }

    @Override
    public void onInitializeServer() {
        GLOBAL_CALLS.add("server");
    }
}
