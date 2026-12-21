package net.minecraftforge.registries;

import net.minecraftforge.eventbus.api.Event;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge register-event shim (v26.10-Alpha.2). Posted on the mod event bus
 * after mod construction and before common setup; DeferredRegister flushes on
 * this event, mirroring Forge's registry-window ordering.
 *
 * @author AprismLab@StarsailsClover
 */
public class RegisterEvent extends Event {

    public RegisterEvent() {
        setCancelable(false);
    }
}