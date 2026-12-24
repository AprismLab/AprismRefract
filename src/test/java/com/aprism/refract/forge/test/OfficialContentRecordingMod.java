package com.aprism.refract.forge.test;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Test fixture shaped like an official Forge 1.21.4 content mod: raw
 * {@code DeferredRegister.create((IForgeRegistry) ForgeRegistries.ITEMS, ...)}
 * and the official {@code RegistryObject} helper methods (v26.10-Alpha.4).
 *
 * @author AprismLab@StarsailsClover
 */
@Mod("officialcontent")
public final class OfficialContentRecordingMod {

    private final DeferredRegister<Object> items;
    private final DeferredRegister<Object> blocks;
    private final RegistryObject<Object> probeItem;
    private final RegistryObject<Object> probeBlock;

    private final int entriesAfterQueue;
    private final boolean getterThrewBeforeFlush;
    private final boolean streamEmptyBeforeFlush;
    private final long streamBeforeFlush;
    private final String orElseBeforeFlush;
    private final String orElseGetBeforeFlush;

    private int registerEventCount;
    private boolean preFlushPresent;
    private String preFlushOrElse;

    private boolean postFlushPresent;
    private String postFlushValue;
    private boolean blockPresent;
    private String blockValue;
    private boolean ifPresentSeen;
    private boolean filterMatchPresent;
    private boolean filterMissPresent;
    private int mappedLength;
    private String flatMapped;
    private String lazyMapped;
    private long streamCount;
    private int entriesAfterFlush;
    private boolean equalsEntry;
    private boolean hashCodeMatches;
    private String orElseGetAfterFlush;
    private String orElseThrowAfterFlush;
    private String orElseAfterFlush;

    public OfficialContentRecordingMod(FMLJavaModLoadingContext context) {
        this.items = DeferredRegister.create(
                (IForgeRegistry) ForgeRegistries.ITEMS, "officialcontent");
        this.blocks = DeferredRegister.create(
                (IForgeRegistry) ForgeRegistries.BLOCKS, "officialcontent");
        this.probeItem = items.register("probe_item", () -> "content-item-token");
        this.probeBlock = blocks.register("probe_block", () -> "content-block-token");

        this.entriesAfterQueue = items.getEntries().size();
        boolean threw = false;
        try {
            probeItem.get();
        } catch (NullPointerException expected) {
            threw = true;
        }
        this.getterThrewBeforeFlush = threw;
        this.streamEmptyBeforeFlush = probeItem.stream().findAny().isEmpty();
        this.streamBeforeFlush = probeItem.stream().count();
        this.orElseBeforeFlush = String.valueOf(probeItem.orElse("fallback"));
        this.orElseGetBeforeFlush = String.valueOf(probeItem.orElseGet(() -> "fallback-get"));

        IEventBus bus = context.getModEventBus();
        // Added before DeferredRegister.register(bus) so the probe observes
        // the unloaded state during the RegisterEvent window.
        bus.addListener(this::onRegister);
        items.register(bus);
        blocks.register(bus);
        bus.addListener(this::onSetup);
    }

    private void onRegister(RegisterEvent event) {
        registerEventCount++;
        if (registerEventCount == 1) {
            preFlushPresent = probeItem.isPresent();
            preFlushOrElse = String.valueOf(probeItem.orElse("pre-fallback"));
        }
    }

    private void onSetup(FMLCommonSetupEvent event) {
        postFlushPresent = probeItem.isPresent();
        postFlushValue = String.valueOf(probeItem.get());
        blockPresent = probeBlock.isPresent();
        blockValue = String.valueOf(probeBlock.get());
        probeItem.ifPresent(value -> ifPresentSeen = "content-item-token".equals(value));
        filterMatchPresent = probeItem.filter(value -> "content-item-token".equals(value)).isPresent();
        filterMissPresent = probeItem.filter(value -> false).isPresent();
        mappedLength = probeItem.map(value -> value.toString().length()).orElse(-1);
        flatMapped = probeItem.flatMap(
                value -> Optional.of(value.toString().toUpperCase(Locale.ROOT)))
                .orElse("none");
        Supplier<String> lazy = probeItem.lazyMap(
                value -> value.toString() + "-lazy");
        lazyMapped = String.valueOf(lazy.get());
        streamCount = probeItem.stream().count();
        entriesAfterFlush = items.getEntries().size();
        RegistryObject<Object> firstEntry = items.getEntries().iterator().next();
        equalsEntry = probeItem.equals(firstEntry);
        hashCodeMatches = probeItem.hashCode() == firstEntry.hashCode();
        orElseAfterFlush = String.valueOf(probeItem.orElse("unused"));
        orElseGetAfterFlush = String.valueOf(probeItem.orElseGet(() -> "unused-get"));
        orElseThrowAfterFlush = String.valueOf(probeItem.orElseThrow(
                () -> new IllegalStateException("absent")));
    }

    public int getEntriesAfterQueue() {
        return entriesAfterQueue;
    }

    public boolean isGetterThrewBeforeFlush() {
        return getterThrewBeforeFlush;
    }

    public boolean isStreamEmptyBeforeFlush() {
        return streamEmptyBeforeFlush;
    }

    public long getStreamBeforeFlush() {
        return streamBeforeFlush;
    }

    public String getOrElseBeforeFlush() {
        return orElseBeforeFlush;
    }

    public String getOrElseGetBeforeFlush() {
        return orElseGetBeforeFlush;
    }

    public int getRegisterEventCount() {
        return registerEventCount;
    }

    public boolean isPreFlushPresent() {
        return preFlushPresent;
    }

    public String getPreFlushOrElse() {
        return preFlushOrElse;
    }

    public boolean isPostFlushPresent() {
        return postFlushPresent;
    }

    public String getPostFlushValue() {
        return postFlushValue;
    }

    public boolean isBlockPresent() {
        return blockPresent;
    }

    public String getBlockValue() {
        return blockValue;
    }

    public boolean isIfPresentSeen() {
        return ifPresentSeen;
    }

    public boolean isFilterMatchPresent() {
        return filterMatchPresent;
    }

    public boolean isFilterMissPresent() {
        return filterMissPresent;
    }

    public int getMappedLength() {
        return mappedLength;
    }

    public String getFlatMapped() {
        return flatMapped;
    }

    public String getLazyMapped() {
        return lazyMapped;
    }

    public long getStreamCount() {
        return streamCount;
    }

    public int getEntriesAfterFlush() {
        return entriesAfterFlush;
    }

    public boolean isEqualsEntry() {
        return equalsEntry;
    }

    public boolean isHashCodeMatches() {
        return hashCodeMatches;
    }

    public String getOrElseGetAfterFlush() {
        return orElseGetAfterFlush;
    }

    public String getOrElseThrowAfterFlush() {
        return orElseThrowAfterFlush;
    }

    public String getOrElseAfterFlush() {
        return orElseAfterFlush;
    }
}