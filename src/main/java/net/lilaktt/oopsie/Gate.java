package net.lilaktt.oopsie;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.HashMap;
import java.util.Map;

public final class Gate {
    public static final long PAUSE_MS = 400;
    public static final long WINDOW_MS = 4000;
    public static final long PASS_MS = 10000;

    private record Pass(Guard guard, String target) {
    }

    public static final class Prompt {
        public final Guard guard;
        public final String target;
        public final Component message;
        private final KeyMapping key;
        private boolean released;
        private long lastTry;

        Prompt(Guard guard, String target, Component message, KeyMapping key, long now) {
            this.guard = guard;
            this.target = target;
            this.message = message;
            this.key = key;
            this.lastTry = now;
        }

        public long age() {
            return now() - lastTry;
        }

        public boolean ready() {
            return released && age() >= PAUSE_MS;
        }
    }

    private static final Map<Pass, Long> PASSES = new HashMap<>();
    private static Prompt prompt;
    private static int blocked;

    private Gate() {
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    public static Prompt prompt() {
        return prompt;
    }

    public static int blocked() {
        return blocked;
    }

    public static boolean allow(Guard guard, String target, Component subject, KeyMapping key) {
        if (!Config.get().on(guard)) {
            return true;
        }
        long now = now();
        Pass pass = new Pass(guard, target);
        Long until = PASSES.get(pass);
        if (until != null && now < until) {
            PASSES.put(pass, now + PASS_MS);
            return true;
        }
        if (prompt != null && prompt.guard == guard && prompt.target.equals(target) && prompt.age() <= WINDOW_MS) {
            if (prompt.ready()) {
                prompt = null;
                PASSES.put(pass, now + PASS_MS);
                return true;
            }
            prompt.lastTry = now;
            prompt.released = false;
            return false;
        }
        expire();
        prompt = new Prompt(guard, target, guard.ask(subject), key, now);
        blocked++;
        if (Config.get().sound) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.DISPENSER_FAIL, 1.3f, 0.35f));
        }
        return false;
    }

    public static void tick() {
        if (prompt != null) {
            if (!prompt.key.isDown()) {
                prompt.released = true;
            }
            if (prompt.age() > WINDOW_MS) {
                expire();
            }
        }
        long now = now();
        PASSES.values().removeIf(until -> now >= until);
    }

    private static void expire() {
        if (prompt != null) {
            prompt = null;
            Config.get().caught++;
        }
    }

    public static void clear() {
        prompt = null;
        PASSES.clear();
    }
}
