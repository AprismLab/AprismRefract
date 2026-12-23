package net.minecraftforge.fml;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim (v26.10-Alpha.3): mod loading stage names used by the
 * official lifecycle-event constructors.
 *
 * @author AprismLab@StarsailsClover
 */
public enum ModLoadingStage {
    ERROR,
    VALIDATE,
    CONSTRUCT,
    COMMON_SETUP,
    SIDED_SETUP,
    ENQUEUE_IMC,
    PROCESS_IMC,
    COMPLETE,
    DONE
}