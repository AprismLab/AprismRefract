package net.minecraftforge.fml.config;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Minimal config-spec contract shim for official Forge binary registration
 * calls (v26.10-Alpha.7).
 *
 * <p>Official Forge's {@code ModLoadingContext.registerConfig} descriptors
 * take {@code IConfigSpec}, not {@code ForgeConfigSpec}. Real mods compiled
 * against Forge therefore link against this interface. This shim declares the
 * non-nightconfig portion of the official interface so a
 * {@code ForgeConfigSpec} can be passed through those descriptors.
 * Nightconfig's {@code CommentedConfig} validation methods and the
 * {@code UnmodifiableConfig} superinterface are not bundled; callers that
 * directly use the full nightconfig API remain out of scope.
 *
 * @param <T> concrete spec type
 * @author AprismLab@StarsailsClover
 */
public interface IConfigSpec<T extends IConfigSpec<T>> {

    /**
     * @return this spec as its concrete type
     */
    @SuppressWarnings("unchecked")
    default T self() {
        return (T) this;
    }

    /**
     * @return whether correction is in progress
     */
    default boolean isCorrecting() {
        return false;
    }

    /**
     * Called after a config reload.
     */
    default void afterReload() {
    }
}