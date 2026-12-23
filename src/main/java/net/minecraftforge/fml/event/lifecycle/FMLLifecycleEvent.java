package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingStage;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim (v26.10-Alpha.2 heritage, aligned in v26.10-Alpha.3):
 * convenience subtype of {@link ParallelDispatchEvent}. Work enqueued through
 * {@link ParallelDispatchEvent#enqueueWork(Runnable)} executes synchronously.
 *
 * @author AprismLab@StarsailsClover
 */
public class FMLLifecycleEvent extends ParallelDispatchEvent {

    public FMLLifecycleEvent() {
        this(null, ModLoadingStage.COMMON_SETUP);
    }

    public FMLLifecycleEvent(ModContainer container, ModLoadingStage stage) {
        super(container, stage);
    }
}