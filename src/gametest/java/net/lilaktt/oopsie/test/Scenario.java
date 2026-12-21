package net.lilaktt.oopsie.test;

import net.lilaktt.oopsie.Config;
import net.lilaktt.oopsie.Gate;
import net.lilaktt.oopsie.Guard;
import net.lilaktt.oopsie.Mc;
import net.lilaktt.oopsie.Oopsie;
import net.lilaktt.oopsie.gui.PromptView;
import net.lilaktt.oopsie.gui.SettingsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;

final class Scenario {
    static final Logger LOG = LoggerFactory.getLogger("OopsieTest");
    private static final BlockPos TARGET = new BlockPos(0, -59, 2);
    private static final Function<Minecraft, KeyMapping> USE = mc -> mc.options.keyUse;
    private static final Function<Minecraft, KeyMapping> ATTACK = mc -> mc.options.keyAttack;
    private static final Function<Minecraft, KeyMapping> DROP = mc -> mc.options.keyDrop;
    private final List<String> failures = new ArrayList<>();
    private final Harness game;

    Scenario(Harness game) {
        this.game = game;
    }

    private void check(boolean ok, String what) {
        LOG.info("[check] {} {}", ok ? "ok  " : "FAIL", what);
        if (!ok) {
            failures.add(what);
        }
    }

    private void run(String... commands) {
        for (String command : commands) {
            game.command(command);
        }
    }

    private static String enchanted(String item, String enchantment, int level) {
        //#if MC >= 1.21.5
        return item + "[enchantments={\"minecraft:" + enchantment + "\":" + level + "}]";
        //#elseif MC >= 1.20.5
        return item + "[enchantments={levels:{\"minecraft:" + enchantment + "\":" + level + "}}]";
        //#else
        return item + "{Enchantments:[{id:\"minecraft:" + enchantment + "\",lvl:" + level + "s}]}";
        //#endif
    }

    private static String fullShulker() {
        //#if MC >= 1.20.5
        return "white_shulker_box[container=[{slot:0,item:{id:\"minecraft:dirt\",count:1}}]]";
        //#else
        return "white_shulker_box{BlockEntityTag:{Items:[{Slot:0b,id:\"minecraft:dirt\",Count:1b}]}}";
        //#endif
    }

    private static String named(String name) {
        //#if MC >= 1.21.5
        return "CustomName:\"" + name + "\"";
        //#else
        return "CustomName:'\"" + name + "\"'";
        //#endif
    }

    private Block at(BlockPos pos) {
        return game.fromServer(server -> server.overworld().getBlockState(pos).getBlock());
    }

    private boolean is(String block) {
        return BuiltInRegistries.BLOCK.getKey(at(TARGET)).getPath().equals(block);
    }

    private void target(String block) {
        run("setblock 0 -59 2 " + block);
        fresh();
    }

    private void fresh() {
        game.onClient(mc -> Gate.clear());
        game.waitTicks(4);
    }

    private void hold(String item) {
        run("item replace entity @p weapon.mainhand with " + item);
        game.waitTicks(4);
    }

    private void offhand(String item) {
        run("item replace entity @p weapon.offhand with " + item);
        game.waitTicks(4);
    }

    private void pause() {
        LockSupport.parkNanos((Gate.PAUSE_MS + 50) * 1_000_000L);
        game.waitTicks(8);
    }

    private boolean asking(Guard guard) {
        return game.fromClient(mc -> Gate.prompt() != null && Gate.prompt().guard == guard);
    }

    private boolean quiet() {
        return game.fromClient(mc -> Gate.prompt() == null);
    }

    private int held() {
        return game.fromClient(mc -> mc.player.getMainHandItem().getCount());
    }

    private Entity find(String type) {
        return game.fromServer(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                for (Entity entity : level.getAllEntities()) {
                    if (entity.isAlive() && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().equals(type)) {
                        return entity;
                    }
                }
            }
            return null;
        });
    }

    private float health(String type) {
        return find(type) instanceof LivingEntity living ? living.getHealth() : -1;
    }

    private boolean hurt(String type, float before) {
        for (int i = 0; i < 40; i++) {
            if (health(type) < before) {
                return true;
            }
            game.waitTicks(1);
        }
        return false;
    }

    private void spawn(String type, String data) {
        run("kill @e[type=slime]");
        run("tp @p 0.5 -60 0.5 0 25");
        run("summon " + type + " 0.5 -60 2.3 {NoAI:1b,Silent:1b" + data + "}");
        game.waitTicks(12);
        fresh();
    }

    private void remove(String type) {
        run("kill @e[type=" + type + "]");
        game.waitTicks(25);
    }

    void run() {
        game.onClient(mc -> Config.reset());
        run("gamemode survival @p", "time set 6000",
                //#if MC >= 1.21.11
                "gamerule spawn_mobs false", "gamerule advance_time false",
                //#else
                "gamerule doMobSpawning false", "gamerule doDaylightCycle false",
                //#endif
                "effect give @p resistance infinite 5 true", "tp @p 0.5 -60 0.5 0 5");
        game.waitTicks(20);
        tools();
        blocks();
        items();
        mobs();
        switches();
        nether();
        screens();
        if (failures.isEmpty()) {
            LOG.info("[check] all checks passed");
        } else {
            LOG.error("[check] FAIL {} failed: {}", failures.size(), failures);
        }
    }

    private void tools() {
        hold("iron_axe");
        target("oak_log");
        int before = game.fromClient(mc -> PromptView.drawn());
        game.press(USE, 1);
        check(at(TARGET) == Blocks.OAK_LOG, "first axe click does not strip the log");
        check(asking(Guard.AXE), "the axe prompt is shown");
        check(game.fromClient(mc -> PromptView.drawn()) > before, "the prompt is drawn on the HUD");
        game.screenshot("oopsie_axe");
        check(game.tapeOn("oopsie_axe"), "the prompt can be seen over the chat");
        hasty();
        pause();
        game.press(USE, 1);
        check(at(TARGET) == Blocks.STRIPPED_OAK_LOG, "a deliberate second click strips the log");
        run("setblock 0 -59 2 birch_log");
        game.waitTicks(4);
        game.press(USE, 1);
        check(at(TARGET) == Blocks.STRIPPED_BIRCH_LOG, "the next log needs no new confirmation");

        target("oak_log");
        game.press(USE, 40);
        check(at(TARGET) == Blocks.OAK_LOG, "holding the button never confirms");
        target("exposed_copper");
        game.press(USE, 1);
        check(asking(Guard.AXE) && is("exposed_copper"), "scraping copper asks first");
        target("waxed_copper_block");
        game.press(USE, 1);
        check(asking(Guard.AXE) && is("waxed_copper_block"), "scraping wax asks first");
        target("oak_planks");
        game.press(USE, 1);
        check(quiet(), "an axe on planks needs no prompt");

        offhand("torch 4");
        target("oak_log");
        game.press(USE, 1);
        check(at(TARGET) == Blocks.OAK_LOG, "the log stays whole with a torch in the other hand");
        check(at(TARGET.north()) == Blocks.WALL_TORCH, "the torch is placed instead");
        check(quiet(), "no prompt when the torch was placed");
        run("setblock 0 -59 1 air");
        offhand("shield");
        target("oak_log");
        game.press(USE, 1);
        //#if MC >= 1.21
        check(at(TARGET) == Blocks.OAK_LOG && quiet(), "no prompt when a shield is raised instead");
        //#else
        check(at(TARGET) == Blocks.OAK_LOG && asking(Guard.AXE), "the axe still asks first with a shield in the other hand");
        fresh();
        //#endif
        offhand("air");

        hold("iron_shovel");
        target("grass_block");
        game.press(USE, 1);
        check(asking(Guard.SHOVEL) && at(TARGET) == Blocks.GRASS_BLOCK, "a shovel on grass asks first");
        pause();
        game.press(USE, 1);
        check(at(TARGET) == Blocks.DIRT_PATH, "a deliberate second click makes a path");
    }

    private void blocks() {
        target("budding_amethyst");
        hold(enchanted("netherite_pickaxe", "efficiency", 5));
        game.press(ATTACK, 40);
        check(at(TARGET) == Blocks.BUDDING_AMETHYST, "holding attack does not break budding amethyst");
        check(asking(Guard.NEVER_DROPS), "the amethyst prompt is shown");
        pause();
        game.press(ATTACK, 40);
        check(at(TARGET) == Blocks.AIR, "a second try breaks it");
        target("stone");
        game.press(ATTACK, 30);
        check(at(TARGET) == Blocks.AIR, "ordinary blocks break as usual");
        target("diamond_ore");
        hold("wooden_pickaxe");
        game.press(ATTACK, 1);
        check(asking(Guard.WRONG_TOOL), "wooden pickaxe on diamond ore asks first");
        game.screenshot("oopsie_ore");
        target("ender_chest[facing=north]");
        hold("diamond_pickaxe");
        game.press(ATTACK, 1);
        check(asking(Guard.SILK_TOUCH), "ender chest without Silk Touch asks first");
        fresh();
        hold(enchanted("diamond_pickaxe", "silk_touch", 1));
        game.press(ATTACK, 1);
        check(quiet(), "Silk Touch needs no prompt");
        target("air");
    }

    private void items() {
        hold(enchanted("diamond_sword", "sharpness", 5));
        game.press(DROP, 1);
        check(asking(Guard.VALUABLES), "dropping an enchanted sword asks first");
        check(held() == 1, "the sword is still in hand");
        game.screenshot("oopsie_drop");
        pause();
        game.press(DROP, 1);
        check(held() == 0, "the second press drops it");
        hold("diamond_pickaxe");
        fresh();
        game.press(DROP, 1);
        check(asking(Guard.VALUABLES) && held() == 1, "dropping plain diamond gear asks first");
        hold(fullShulker());
        fresh();
        game.press(DROP, 1);
        check(asking(Guard.VALUABLES) && held() == 1, "dropping a full shulker box asks first");
        hold("white_shulker_box");
        fresh();
        game.press(DROP, 1);
        check(held() == 0, "an empty shulker box drops at once");
        hold("dirt 4");
        game.press(DROP, 1);
        check(held() == 3, "dirt drops at once");
        run("kill @e[type=item]");

        hold("netherite_sword");
        game.onClient(mc -> Mc.setScreen(new InventoryScreen(mc.player)));
        game.waitTicks(6);
        fresh();
        int before = game.fromClient(mc -> PromptView.drawn());
        game.onClient(Scenario::throwFromInventory);
        game.waitTicks(6);
        check(asking(Guard.VALUABLES) && held() == 1, "throwing a sword out of the inventory asks first");
        check(game.fromClient(mc -> PromptView.drawn()) > before, "the prompt is drawn over the inventory");
        game.screenshot("oopsie_inventory");
        check(game.tapeOn("oopsie_inventory"), "the prompt can be seen over the inventory");
        game.onClient(mc -> mc.player.closeContainer());
        game.waitTicks(6);

        hold("enchanted_golden_apple");
        run("effect give @p hunger 2 255 true");
        fresh();
        game.press(USE, 45);
        check(asking(Guard.GOLDEN_APPLE) && held() == 1, "eating a Notch apple asks first");
        hold("air");
    }

    private static void throwFromInventory(Minecraft mc) {
        try {
            Screen screen = Mc.screen();
            Slot slot = null;
            for (Slot candidate : ((AbstractContainerScreen<?>) screen).getMenu().slots) {
                if (candidate.getItem().is(Items.NETHERITE_SWORD)) {
                    slot = candidate;
                }
            }
            Object clicked = slot;
            //#if MC >= 26.4
            for (var child : screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.inventory.SlotGroup group) {
                    for (var widget : group.children()) {
                        if (widget.slot() == slot) {
                            clicked = widget;
                        }
                    }
                }
            }
            //#endif
            for (Method method : AbstractContainerScreen.class.getDeclaredMethods()) {
                Class<?>[] types = method.getParameterTypes();
                if (types.length == 4 && types[1] == int.class && types[2] == int.class && types[3] == ContainerInput.class && types[0].isInstance(clicked)) {
                    method.setAccessible(true);
                    method.invoke(screen, clicked, slot.index, 1, ContainerInput.THROW);
                    return;
                }
            }
            throw new IllegalStateException("slotClicked not found");
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }

    private void hasty() {
        for (int attempt = 0; attempt < 6; attempt++) {
            target("oak_log");
            fresh();
            long start = System.nanoTime() / 1_000_000;
            game.tap(USE);
            game.tap(USE);
            long took = System.nanoTime() / 1_000_000 - start;
            game.waitTicks(4);
            boolean whole = at(TARGET) == Blocks.OAK_LOG;
            LOG.info("hasty attempt {}: {} ms, whole {}", attempt, took, whole);
            if (whole || took < Gate.PAUSE_MS) {
                check(whole, "a hasty second click is still held back");
                return;
            }
        }
        check(false, "a hasty second click could be measured without lag");
    }

    private void spam() {
        for (int attempt = 0; attempt < 6; attempt++) {
            spawn("villager", "");
            float full = health("villager");
            long last = 0;
            long gap = 0;
            for (int i = 0; i < 20; i++) {
                game.tap(ATTACK);
                long now = System.nanoTime() / 1_000_000;
                gap = last == 0 ? 0 : Math.max(gap, now - last);
                last = now;
            }
            game.waitTicks(4);
            boolean unhurt = full > 0 && health("villager") == full;
            remove("villager");
            LOG.info("spam attempt {}: longest gap {} ms, unhurt {}", attempt, gap, unhurt);
            if (unhurt || gap < Gate.PAUSE_MS - 60) {
                check(unhurt, "spam clicking never hits a villager");
                return;
            }
        }
        check(false, "spam clicking could be measured without lag");
    }

    private void mobs() {
        run("tp @p 0.5 -60 0.5 0 25");
        spawn("wolf", "");
        run("data modify entity @e[type=wolf,limit=1] Owner set from entity @p UUID");
        game.waitTicks(10);
        float full = health("wolf");
        game.press(ATTACK, 1);
        check(asking(Guard.PETS), "the pet prompt is shown");
        check(full > 0 && health("wolf") == full, "the first hit on a pet is held back");
        game.screenshot("oopsie_pet");
        check(game.tapeOn("oopsie_pet"), "the prompt can be seen while aiming at a pet");
        pause();
        game.press(ATTACK, 1);
        check(hurt("wolf", full), "a deliberate second hit lands");
        remove("wolf");

        spam();
        spawn("iron_golem", "");
        game.press(ATTACK, 1);
        check(asking(Guard.VILLAGERS), "hitting an iron golem asks first");
        remove("iron_golem");
        spawn("cow", "," + named("Bessie"));
        game.press(ATTACK, 1);
        check(asking(Guard.NAMED), "hitting a named cow asks first");
        remove("cow");
        spawn("armor_stand", "");
        game.press(ATTACK, 1);
        check(asking(Guard.DECORATIONS), "hitting an armor stand asks first");
        remove("armor_stand");
        spawn("husk", "," + named("Bob"));
        float husk = health("husk");
        game.press(ATTACK, 1);
        check(quiet(), "no prompt for a monster");
        check(husk > 0 && hurt("husk", husk), "monsters can be hit at once, named or not");
        remove("husk");
        spawn("pig", "");
        float pig = health("pig");
        game.press(ATTACK, 1);
        check(pig > 0 && hurt("pig", pig), "a stray animal can be hit at once");
        remove("pig");
    }

    private void switches() {
        run("gamemode creative @p", "tp @p 0.5 -60 0.5 0 5");
        hold("iron_axe");
        target("oak_log");
        game.press(USE, 1);
        check(at(TARGET) == Blocks.STRIPPED_OAK_LOG, "creative mode is left alone");
        run("gamemode survival @p");
        target("oak_log");
        game.onClient(mc -> Config.get().enabled = false);
        game.press(USE, 1);
        check(at(TARGET) == Blocks.STRIPPED_OAK_LOG, "switched off means off");
        game.onClient(mc -> Config.get().enabled = true);
    }

    private void nether() {
        String in = "execute in minecraft:the_nether run ";
        run("effect give @p slow_falling infinite 0 true", "effect give @p fire_resistance infinite 0 true",
                in + "forceload add 0 0");
        game.waitTicks(40);
        run(in + "fill -3 99 -3 3 99 5 stone", in + "fill -3 100 -3 3 103 5 air",
                in + "setblock 0 100 2 red_bed[facing=south,part=foot]", in + "setblock 0 100 3 red_bed[facing=south,part=head]",
                in + "tp @p 0.5 100 0.5 0 38");
        hold("air");
        check(game.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER && Mc.screen() == null, 600), "the Nether opens");
        game.waitTicks(60);
        fresh();
        game.press(USE, 1);
        check(asking(Guard.EXPLOSIVE_BED), "a bed in the Nether asks first");
        check(game.fromServer(server -> server.getLevel(Level.NETHER).getBlockState(new BlockPos(0, 100, 2)).getBlock() instanceof BedBlock),
                "the bed did not explode");
        game.screenshot("oopsie_bed");
    }

    private void screens() {
        game.onClient(mc -> Mc.setScreen(new SettingsScreen(null)));
        game.waitTicks(6);
        check(game.fromClient(mc -> Mc.screen() instanceof SettingsScreen), "the settings screen opens");
        game.screenshot("oopsie_settings");
        game.onClient(mc -> Mc.screen().onClose());
        game.waitTicks(4);
        check(game.fromClient(mc -> Mc.screen() == null), "the settings screen closes");
        game.onClient(mc -> Oopsie.openSettings());
        game.waitTicks(4);
        check(game.fromClient(mc -> Mc.screen() instanceof SettingsScreen), "the command opens the settings");
        game.onClient(mc -> Mc.screen().onClose());
    }
}
