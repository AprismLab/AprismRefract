package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingStage;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: fired when mods process inter-mod communication.
 *
 * @author AprismLab@StarsailsClover
 */
public class InterModProcessEvent extends FMLLifecycleEvent {

    public InterModProcessEvent() {
        super(null, ModLoadingStage.PROCESS_IMC);
    }

    public InterModProcessEvent(ModContainer container, ModLoadingStage stage) {
        super(container, stage);
    }
}