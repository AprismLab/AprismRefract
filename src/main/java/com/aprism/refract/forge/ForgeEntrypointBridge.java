package com.aprism.refract.forge;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Bridges Forge (legacy FML) loader conventions onto Aprism.
 *
 * <p>Discovery scans raw jar bytecode for runtime-visible
 * {@code net.minecraftforge.fml.common.Mod} annotations whose value matches
 * the mod id. Construction is initialization: matching official Forge
 * 1.21.4, the bridge first injects an
 * {@link FMLJavaModLoadingContext}-typed constructor, then retains Aprism's
 * Alpha.2 shim forms {@code (IEventBus, ModContainer)} and
 * {@code (IEventBus)}, then the no-arg constructor. During construction it
 * binds {@link ModLoadingContext} so both the injected context and legacy
 * {@code FMLJavaModLoadingContext.get().getModEventBus()} calls return the
 * injected mod bus.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ForgeEntrypointBridge {

    /** The runtime-visible descriptor of the Forge {@code @Mod} annotation. */
    private static final String MOD_ANNOTATION_DESC = "Lnet/minecraftforge/fml/common/Mod;";

    /** The runtime-visible descriptor of {@code @Mod.EventBusSubscriber}. */
    private static final String SUBSCRIBER_ANNOTATION_DESC =
            "Lnet/minecraftforge/fml/common/Mod$EventBusSubscriber;";

    /**
     * Discovered {@code @Mod.EventBusSubscriber} class metadata.
     *
     * @param className binary class name
     * @param bus       {@code FORGE} or {@code MOD}
     * @param dists     distribution-side filter names (defaults to both sides)
     */
    public record EventBusSubscriberClass(String className, String bus,
            List<String> dists) {
    }

    private ForgeEntrypointBridge() {
    }

    /**
     * Scans a mod jar for classes annotated with {@code @Mod.EventBusSubscriber}
     * (v26.10-Alpha.9). Only classes whose annotation modid is empty or equals
     * the given mod id are returned.
     *
     * @param jarFile mod jar
     * @param modId   owning mod id
     * @return discovered subscriber metadata in jar order
     */
    public static List<EventBusSubscriberClass> findEventBusSubscribers(
            Path jarFile, String modId) {
        List<EventBusSubscriberClass> result = new ArrayList<>();
        try (FileSystem fs = FileSystems.newFileSystem(jarFile, (ClassLoader) null)) {
            try (Stream<Path> stream = Files.walk(fs.getPath("/"))) {
                List<Path> classFiles = stream
                        .filter(p -> p.toString().endsWith(".class"))
                        .filter(p -> !p.toString().contains("module-info"))
                        .toList();
                for (Path classFile : classFiles) {
                    EventBusSubscriberClass found = scanForSubscriber(classFile, modId);
                    if (found != null) {
                        result.add(found);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to scan mod jar for event subscribers: " + jarFile, e);
        }
        return result;
    }

    private static EventBusSubscriberClass scanForSubscriber(Path classFile,
            String modId) {
        try (InputStream in = Files.newInputStream(classFile)) {
            ClassReader reader = new ClassReader(in);
            SubscriberAnnotationFinder finder = new SubscriberAnnotationFinder(modId);
            reader.accept(finder, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
            return finder.result();
        } catch (IOException e) {
            return null;
        }
    }

    /** Scans a mod jar for classes annotated with Forge's {@code @Mod}. */
    public static List<String> findModClasses(Path jarFile, String modId) {
        List<String> result = new ArrayList<>();
        try (FileSystem fs = FileSystems.newFileSystem(jarFile, (ClassLoader) null)) {
            try (Stream<Path> stream = Files.walk(fs.getPath("/"))) {
                List<Path> classFiles = stream
                        .filter(p -> p.toString().endsWith(".class"))
                        .filter(p -> !p.toString().contains("module-info"))
                        .toList();
                for (Path classFile : classFiles) {
                    String binaryName = scanForMod(classFile, modId);
                    if (binaryName != null) {
                        result.add(binaryName);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to scan mod jar for @Mod classes: " + jarFile, e);
        }
        return result;
    }

    //GitHub@AprismLab | AprismLab@StarsailsClover

    private static String scanForMod(Path classFile, String modId) {
        try (InputStream in = Files.newInputStream(classFile)) {
            ClassReader reader = new ClassReader(in);
            ModAnnotationFinder finder = new ModAnnotationFinder(modId);
            reader.accept(finder, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
            return finder.isMatch() ? finder.className.replace('/', '.') : null;
        } catch (IOException e) {
            return null;
        }
    }

    //GitHub@AprismLab | AprismLab@StarsailsClover

    /**
     * Instantiates a Forge entrypoint class without a mod-id context.
     *
     * @param clazz    the Forge {@code @Mod} entrypoint class
     * @param eventBus the mod-scoped event bus to inject
     * @return the constructed mod instance
     */
    public static Object construct(Class<?> clazz, IEventBus eventBus) {
        return construct(clazz, eventBus, null);
    }

    /**
     * Instantiates a Forge entrypoint class with a bound loading context.
     *
     * @param clazz    the Forge {@code @Mod} entrypoint class
     * @param eventBus the mod-scoped event bus to inject
     * @param modId    the owning mod id (may be null for direct tests)
     * @return the constructed mod instance
     */
    public static Object construct(Class<?> clazz, IEventBus eventBus, String modId) {
        ModContainer container = new ModContainer(modId);
        FMLJavaModLoadingContext javaContext =
                new FMLJavaModLoadingContext(container, eventBus);
        ModLoadingContext.enter(javaContext);
        try {
            // Official Forge 1.21.4 constructor injection: the only injectable
            // constructor form is (FMLJavaModLoadingContext) or no-arg.
            try {
                var ctor = clazz.getDeclaredConstructor(
                        FMLJavaModLoadingContext.class);
                ctor.setAccessible(true);
                return ctor.newInstance(javaContext);
            } catch (NoSuchMethodException ignored) {
                // fall through to Aprism Alpha.2 shim forms
            }
            try {
                var ctor = clazz.getDeclaredConstructor(IEventBus.class, ModContainer.class);
                ctor.setAccessible(true);
                return ctor.newInstance(eventBus, container);
            } catch (NoSuchMethodException ignored) {
                // fall through to classic constructors
            }
            try {
                var ctor = clazz.getDeclaredConstructor(IEventBus.class);
                ctor.setAccessible(true);
                return ctor.newInstance(eventBus);
            } catch (NoSuchMethodException ignored) {
                var ctor = clazz.getDeclaredConstructor();
                ctor.setAccessible(true);
                return ctor.newInstance();
            }
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new RuntimeException("Failed to construct Forge entrypoint "
                    + clazz.getName(), cause);
        } finally {
            ModLoadingContext.exit();
        }
    }

    //GitHub@AprismLab | AprismLab@StarsailsClover

    private static final class ModAnnotationFinder extends ClassVisitor {
        private final String modId;
        String className;
        private String annotationValue;

        ModAnnotationFinder(String modId) {
            super(Opcodes.ASM9);
            this.modId = modId;
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                String superName, String[] interfaces) {
            this.className = name;
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (visible && MOD_ANNOTATION_DESC.equals(descriptor)) {
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(String name, Object value) {
                        if ("value".equals(name)) {
                            annotationValue = String.valueOf(value);
                        }
                    }
                };
            }
            return super.visitAnnotation(descriptor, visible);
        }

        boolean isMatch() {
            return modId != null && modId.equals(annotationValue);
        }
    }

    private static final class SubscriberAnnotationFinder extends ClassVisitor {
        private final String modId;
        String className;
        boolean annotated;
        String annotationModId = "";
        String bus = "FORGE";
        final List<String> dists = new ArrayList<>();
        boolean sawDistArray;

        SubscriberAnnotationFinder(String modId) {
            super(Opcodes.ASM9);
            this.modId = modId;
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                String superName, String[] interfaces) {
            this.className = name;
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (visible && SUBSCRIBER_ANNOTATION_DESC.equals(descriptor)) {
                annotated = true;
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(String name, Object value) {
                        if ("modid".equals(name) && value != null) {
                            annotationModId = String.valueOf(value);
                        }
                    }

                    @Override
                    public void visitEnum(String name, String enumDesc, String value) {
                        if ("bus".equals(name) && value != null) {
                            bus = value;
                        }
                    }

                    @Override
                    public AnnotationVisitor visitArray(String name) {
                        if (!"value".equals(name)) {
                            return null;
                        }
                        sawDistArray = true;
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visitEnum(String n, String d, String value) {
                                if (value != null) {
                                    dists.add(value);
                                }
                            }
                        };
                    }
                };
            }
            return super.visitAnnotation(descriptor, visible);
        }

        EventBusSubscriberClass result() {
            if (!annotated || modId == null) {
                return null;
            }
            if (!annotationModId.isEmpty() && !annotationModId.equals(modId)) {
                return null;
            }
            List<String> effectiveDists = sawDistArray ? List.copyOf(dists)
                    : List.of("CLIENT", "DEDICATED_SERVER");
            return new EventBusSubscriberClass(className.replace('/', '.'),
                    bus == null ? "FORGE" : bus, effectiveDists);
        }
    }
}