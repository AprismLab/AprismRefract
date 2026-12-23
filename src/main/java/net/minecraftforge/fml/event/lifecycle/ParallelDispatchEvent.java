package net.minecraftforge.fml.event.lifecycle;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingStage;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim (v26.10-Alpha.3): parallel-dispatch lifecycle base.
 *
 * <p>Official Forge 1.21.4 mods call {@code event.enqueueWork(...)} with a
 * bytecode signature returning {@link CompletableFuture}. Under Aprism the
 * work executes synchronously on the current thread and a completed future
 * is returned; Forge's parallel executor is intentionally not replicated.
 *
 * @author AprismLab@StarsailsClover
 */
public class ParallelDispatchEvent extends ModLifecycleEvent {

    private final ModLoadingStage stage;

    public ParallelDispatchEvent(ModContainer container, ModLoadingStage stage) {
        super(container);
        this.stage = stage == null ? ModLoadingStage.COMMON_SETUP : stage;
    }

    /**
     * Runs lifecycle work synchronously and returns a completed future.
     *
     * @param work the work to run
     * @return a completed future after the work ran
     */
    public CompletableFuture<Void> enqueueWork(Runnable work) {
        if (work != null) {
            work.run();
        }
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Runs lifecycle work synchronously and returns a completed future.
     *
     * @param work the work supplier
     * @param <T>  result type
     * @return a completed future holding the supplier result
     */
    public <T> CompletableFuture<T> enqueueWork(Supplier<T> work) {
        return CompletableFuture.completedFuture(work == null ? null : work.get());
    }

    /**
     * @return the mod loading stage associated with this event
     */
    public ModLoadingStage getStage() {
        return stage;
    }
}