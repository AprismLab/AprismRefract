package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.eventbus.api.Event;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: base class for mod lifecycle events. Lifecycle events
 * are fired through the mod-scoped {@code IEventBus} during the Aprism
 * lifecycle phases. {@link #enqueueWork(Runnable)} runs work immediately on
 * the current thread; Forge's parallel dispatch executor is not replicated.
 *
 * @author AprismLab@StarsailsClover
 */
public abstract class FMLLifecycleEvent extends Event {

    /**
     * Runs lifecycle work. Under this shim the work executes synchronously.
     *
     * @param work the work to run
     */
    public void enqueueWork(Runnable work) {
        if (work != null) {
            work.run();
        }
    }
}