package net.lilaktt.oopsie.test;

//#if FABRIC
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#elseif NEOFORGE
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
//#else
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
//#endif
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
//#if MC < 26.1
import net.minecraft.world.flag.FeatureFlags;
//#if MC >= 1.21.11
import net.minecraft.world.level.gamerules.GameRules;
//#else
import net.minecraft.world.level.GameRules;
//#endif
//#endif
//#if MC >= 1.21.6
import net.minecraft.network.chat.Component;
//#endif
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

//#if MC >= 26.3
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLVideo;
//#else
import org.lwjgl.glfw.GLFW;
//#endif

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

final class Harness {
    private static final AtomicLong TICKS = new AtomicLong();
    private static boolean started;
    private static boolean inputOff;
    private static volatile boolean createWorld;

    static void install() {
        //#if FABRIC
        ClientTickEvents.END_CLIENT_TICK.register(Harness::onTick);
        //#elseif NEOFORGE
        NeoForge.EVENT_BUS.addListener(Harness::onClientTick);
        //#else
        MinecraftForge.EVENT_BUS.addListener(Harness::onClientTick);
        //#endif
    }

    //#if NEOFORGE
    private static void onClientTick(ClientTickEvent.Post event) {
        onTick(Minecraft.getInstance());
    }
    //#elseif FORGE
    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            onTick(Minecraft.getInstance());
        }
    }
    //#endif

    private static void onTick(Minecraft mc) {
        ignoreRealInput(mc);
        synchronized (TICKS) {
            TICKS.incrementAndGet();
            TICKS.notifyAll();
        }
        if (!started) {
            mc.options.pauseOnLostFocus = false;
        }
        if (!started && mc.options.onboardAccessibility) {
            mc.options.onboardAccessibility = false;
            mc.options.save();
            setScreen(mc, new TitleScreen());
        }
        //#if NEOFORGE && MC >= 26.2
        if (!started && noOverlay(mc) && screen(mc) != null && !(screen(mc) instanceof TitleScreen)
                && screen(mc).getClass().getName().startsWith("net.neoforged.")) {
            setScreen(mc, new TitleScreen());
        }
        //#endif
        if (createWorld && noOverlay(mc)) {
            createWorld = false;
            createWorld(mc);
        }
        if (!started && screen(mc) instanceof TitleScreen && noOverlay(mc)) {
            started = true;
            Thread thread = new Thread(() -> new Harness(mc).run(), "Oopsie test");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private static void ignoreRealInput(Minecraft mc) {
        //#if MC >= 1.21.9
        long window = mc.getWindow().handle();
        //#else
        long window = mc.getWindow().getWindow();
        //#endif
        //#if MC >= 26.3
        if (!inputOff) {
            for (int type : new int[]{SDLEvents.SDL_EVENT_KEY_DOWN, SDLEvents.SDL_EVENT_KEY_UP, SDLEvents.SDL_EVENT_TEXT_INPUT,
                    SDLEvents.SDL_EVENT_MOUSE_MOTION, SDLEvents.SDL_EVENT_MOUSE_BUTTON_DOWN, SDLEvents.SDL_EVENT_MOUSE_BUTTON_UP,
                    SDLEvents.SDL_EVENT_MOUSE_WHEEL, SDLEvents.SDL_EVENT_DROP_FILE}) {
                SDLEvents.SDL_SetEventEnabled(type, false);
            }
            SDLVideo.SDL_SetWindowFocusable(window, false);
        }
        SDLMouse.SDL_SetWindowRelativeMouseMode(window, false);
        SDLVideo.SDL_SetWindowMouseGrab(window, false);
        //#else
        if (!inputOff) {
            GLFW.glfwSetKeyCallback(window, null);
            GLFW.glfwSetCharCallback(window, null);
            GLFW.glfwSetCharModsCallback(window, null);
            GLFW.glfwSetCursorPosCallback(window, null);
            GLFW.glfwSetMouseButtonCallback(window, null);
            GLFW.glfwSetScrollCallback(window, null);
            GLFW.glfwSetDropCallback(window, null);
            GLFW.glfwSetWindowFocusCallback(window, null);
        }
        //#if MC < 26.1
        mc.setWindowActive(false);
        //#endif
        GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        //#endif
        inputOff = true;
    }

    private final Minecraft mc;

    private Harness(Minecraft mc) {
        this.mc = mc;
    }

    private void run() {
        try {
            onClient(m -> {
                m.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
                m.options.enableVsync().set(false);
                m.getWindow().setWindowed(1280, 720);
            });
            waitTicks(20);
            createWorld = true;
            if (!waitFor(m -> m.level != null && m.player != null && m.getSingleplayerServer() != null, 2400)) {
                throw new IllegalStateException("the test world did not open");
            }
            waitTicks(20);
            onClient(m -> setScreen(m, null));
            waitTicks(60);
            new Scenario(this).run();
        } catch (Throwable t) {
            Scenario.LOG.error("[check] FAIL test run failed", t);
        } finally {
            shutDown();
        }
    }

    private void shutDown() {
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                return;
            }
            Scenario.LOG.warn("the game did not close; halting");
            Runtime.getRuntime().halt(0);
        }, "Oopsie test watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        try {
            onClient(m -> {
                if (m.level != null) {
                    //#if MC >= 1.21.6
                    m.level.disconnect(Component.empty());
                    //#else
                    m.level.disconnect();
                    //#endif
                }
                //#if MC >= 1.21.6
                m.disconnect(new TitleScreen(), false);
                //#elseif MC >= 1.20.2
                m.disconnect();
                //#else
                m.clearLevel();
                //#endif
            });
            waitFor(m -> m.getSingleplayerServer() == null, 600);
        } catch (Throwable t) {
            Scenario.LOG.warn("leaving the test world failed", t);
        }
        onClient(Minecraft::stop);
    }

    private static Screen screen(Minecraft mc) {
        //#if MC >= 26.2
        return mc.gui.screen();
        //#else
        return mc.screen;
        //#endif
    }

    private static void setScreen(Minecraft mc, Screen screen) {
        //#if MC >= 26.2
        mc.gui.setScreen(screen);
        //#else
        mc.setScreen(screen);
        //#endif
    }

    private static boolean noOverlay(Minecraft mc) {
        //#if MC >= 26.2
        return mc.gui.overlay() == null;
        //#else
        return mc.getOverlay() == null;
        //#endif
    }

    private static RenderTarget mainTarget(Minecraft mc) {
        //#if MC >= 26.2
        return mc.gameRenderer.mainRenderTarget();
        //#else
        return mc.getMainRenderTarget();
        //#endif
    }

    private static void createWorld(Minecraft mc) {
        //#if MC >= 26.1
        LevelSettings settings = new LevelSettings("oopsie_test", GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.EASY, false, false), true, WorldDataConfiguration.DEFAULT);
        //#else
        //#if MC >= 1.21.2
        GameRules rules = new GameRules(FeatureFlags.DEFAULT_FLAGS);
        //#else
        GameRules rules = new GameRules();
        //#endif
        LevelSettings settings = new LevelSettings("oopsie_test", GameType.CREATIVE, false, Difficulty.EASY, true, rules,
                WorldDataConfiguration.DEFAULT);
        //#endif
        mc.createWorldOpenFlows().createFreshLevel("oopsie_test_" + System.currentTimeMillis(), settings,
                new WorldOptions(1L, false, false),
                //#if MC >= 1.21.2
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                //#else
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                //#endif
                //#if MC >= 1.20.3
                , null
                //#endif
        );
    }

    void waitTicks(int ticks) {
        long until = TICKS.get() + ticks;
        synchronized (TICKS) {
            while (TICKS.get() < until) {
                try {
                    TICKS.wait(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    boolean waitFor(Predicate<Minecraft> condition, int maxTicks) {
        for (int i = 0; i <= maxTicks; i++) {
            if (fromClient(condition::test)) {
                return true;
            }
            waitTicks(1);
        }
        return false;
    }

    void onClient(Consumer<Minecraft> action) {
        fromClient(m -> {
            action.accept(m);
            return null;
        });
    }

    <T> T fromClient(Function<Minecraft, T> action) {
        CompletableFuture<T> result = mc.submit(() -> action.apply(mc));
        return result.join();
    }

    <T> T fromServer(Function<MinecraftServer, T> action) {
        MinecraftServer server = fromClient(Minecraft::getSingleplayerServer);
        return server.submit(() -> action.apply(server)).join();
    }

    void command(String command) {
        fromServer(server -> {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            return null;
        });
        int executed = fromServer(MinecraftServer::getTickCount);
        waitFor(m -> m.getSingleplayerServer() == null || m.getSingleplayerServer().getTickCount() >= executed + 2, 400);
        waitTicks(1);
    }

    void screenshot(String name) {
        waitTicks(2);
        //#if MC >= 1.21.6
        onClient(m -> Screenshot.grab(m.gameDirectory, name + ".png", mainTarget(m), 1, message -> { }));
        //#else
        onClient(m -> Screenshot.grab(m.gameDirectory, name + ".png", mainTarget(m), message -> { }));
        //#endif
        waitTicks(2);
    }

    boolean tapeOn(String name) {
        File file = new File(mc.gameDirectory, "screenshots/" + name + ".png");
        for (int attempt = 0; attempt < 100; attempt++) {
            try {
                BufferedImage image = file.isFile() ? ImageIO.read(file) : null;
                if (image != null) {
                    int found = 0;
                    for (int y = 0; y < image.getHeight(); y++) {
                        for (int x = 0; x < image.getWidth(); x++) {
                            if ((image.getRGB(x, y) & 0xFFFFFF) == 0xF2B61C) {
                                found++;
                            }
                        }
                    }
                    Scenario.LOG.info("{}: {} tape pixels", name, found);
                    return found > 400;
                }
            } catch (IOException | RuntimeException e) {
                Scenario.LOG.info("{} is not ready yet", name);
            }
            waitTicks(2);
        }
        return false;
    }

    void tap(Function<Minecraft, KeyMapping> key) {
        hold(key, 1);
        waitTicks(1);
    }

    void press(Function<Minecraft, KeyMapping> key, int ticks) {
        hold(key, ticks);
        waitTicks(4);
    }

    private void hold(Function<Minecraft, KeyMapping> key, int ticks) {
        onClient(m -> {
            grabMouse(m);
            KeyMapping.click(key.apply(m).getDefaultKey());
            key.apply(m).setDown(true);
        });
        waitTicks(ticks);
        onClient(m -> key.apply(m).setDown(false));
    }

    private static void grabMouse(Minecraft mc) {
        try {
            for (Field field : MouseHandler.class.getDeclaredFields()) {
                if (mc.mouseHandler.isMouseGrabbed()) {
                    return;
                }
                if (field.getType() == boolean.class) {
                    field.setAccessible(true);
                    boolean before = field.getBoolean(mc.mouseHandler);
                    field.setBoolean(mc.mouseHandler, true);
                    if (!mc.mouseHandler.isMouseGrabbed()) {
                        field.setBoolean(mc.mouseHandler, before);
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
