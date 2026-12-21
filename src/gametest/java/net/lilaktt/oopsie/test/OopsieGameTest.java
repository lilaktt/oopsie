package net.lilaktt.oopsie.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lilaktt.oopsie.Config;
import net.lilaktt.oopsie.Gate;
import net.lilaktt.oopsie.Guard;
import net.lilaktt.oopsie.gui.SettingsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public final class OopsieGameTest implements FabricClientGameTest {
    private static final Logger LOG = LoggerFactory.getLogger("OopsieTest");
    private static final BlockPos TARGET = new BlockPos(0, -59, 2);
    private final List<String> failures = new ArrayList<>();
    private ClientGameTestContext context;
    private TestSingleplayerContext world;

    private void check(boolean ok, String what) {
        LOG.info("[check] {} {}", ok ? "ok  " : "FAIL", what);
        if (!ok) {
            failures.add(what);
        }
    }

    private void run(String command) {
        world.getServer().runCommand(command);
    }

    private Block at(BlockPos pos) {
        return world.getServer().computeOnServer(server -> server.overworld().getBlockState(pos).getBlock());
    }

    private void target(String block) {
        run("setblock 0 -59 2 " + block);
        context.runOnClient(mc -> Gate.clear());
        context.waitTicks(4);
    }

    private void hold(String item) {
        run("item replace entity @p weapon.mainhand with " + item);
        context.waitTicks(3);
    }

    private void use() {
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(4);
    }

    private void attack() {
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(4);
    }

    private void pause() {
        java.util.concurrent.locks.LockSupport.parkNanos((Gate.PAUSE_MS + 50) * 1_000_000L);
        context.waitTicks(8);
    }

    private boolean asking(Guard guard) {
        return context.computeOnClient(mc -> Gate.prompt() != null && Gate.prompt().guard == guard);
    }

    private float health(String tag) {
        return world.getServer().computeOnServer(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                for (var entity : level.getAllEntities()) {
                    if (entity instanceof LivingEntity living && entity.entityTags().contains(tag)) {
                        return living.getHealth();
                    }
                }
            }
            return -1f;
        });
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        context.runOnClient(mc -> mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0));
        Config.reset();

        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            this.world = world;
            world.getConnection().waitForChunksRender();
            run("gamemode survival @p");
            run("gamerule spawn_mobs false");
            run("gamerule advance_time false");
            run("time set 6000");
            run("effect give @p resistance infinite 5 true");
            run("tp @p 0.5 -60 0.5 0 5");
            context.waitTicks(5);

            hold("iron_axe");
            target("oak_log");
            use();
            check(at(TARGET) == Blocks.OAK_LOG, "first axe click does not strip the log");
            check(asking(Guard.AXE), "the axe prompt is shown");
            context.takeScreenshot("oopsie_axe");
            use();
            check(at(TARGET) == Blocks.OAK_LOG, "a hasty second click is still held back");
            pause();
            use();
            check(at(TARGET) == Blocks.STRIPPED_OAK_LOG, "a deliberate second click strips the log");
            run("setblock 0 -59 2 birch_log");
            context.waitTicks(4);
            use();
            check(at(TARGET) == Blocks.STRIPPED_BIRCH_LOG, "the next log needs no new confirmation");

            target("oak_log");
            context.getInput().holdKeyFor(options -> options.keyUse, 40);
            check(at(TARGET) == Blocks.OAK_LOG, "holding the button never confirms");

            run("item replace entity @p weapon.offhand with torch 4");
            target("oak_log");
            use();
            check(at(TARGET) == Blocks.OAK_LOG, "log stays whole with a torch in the other hand");
            check(at(TARGET.north()) == Blocks.WALL_TORCH, "the torch is placed instead");
            check(!asking(Guard.AXE), "no prompt when the torch was placed");
            run("setblock 0 -59 1 air");
            run("item replace entity @p weapon.offhand with air");

            target("budding_amethyst");
            hold("netherite_pickaxe[enchantments={\"minecraft:efficiency\":5}]");
            context.getInput().holdKeyFor(options -> options.keyAttack, 40);
            check(at(TARGET) == Blocks.BUDDING_AMETHYST, "holding attack does not break budding amethyst");
            check(asking(Guard.NEVER_DROPS), "the amethyst prompt is shown");
            pause();
            context.getInput().holdKeyFor(options -> options.keyAttack, 40);
            check(at(TARGET) == Blocks.AIR, "a second try breaks it");

            target("stone");
            context.getInput().holdKeyFor(options -> options.keyAttack, 30);
            check(at(TARGET) == Blocks.AIR, "ordinary blocks break as usual");

            target("diamond_ore");
            hold("wooden_pickaxe");
            attack();
            check(asking(Guard.WRONG_TOOL), "wooden pickaxe on diamond ore asks first");
            context.takeScreenshot("oopsie_ore");
            target("ender_chest[facing=north]");
            hold("diamond_pickaxe");
            attack();
            check(asking(Guard.SILK_TOUCH), "ender chest without Silk Touch asks first");
            context.runOnClient(mc -> Gate.clear());
            hold("diamond_pickaxe[enchantments={\"minecraft:silk_touch\":1}]");
            attack();
            check(!asking(Guard.SILK_TOUCH), "Silk Touch needs no prompt");
            target("air");

            hold("diamond_sword[enchantments={\"minecraft:sharpness\":5}]");
            context.getInput().pressKey(options -> options.keyDrop);
            context.waitTicks(4);
            check(asking(Guard.VALUABLES), "dropping an enchanted sword asks first");
            check(context.computeOnClient(mc -> mc.player.getMainHandItem().is(Items.DIAMOND_SWORD)), "the sword is still in hand");
            context.takeScreenshot("oopsie_drop");
            pause();
            context.getInput().pressKey(options -> options.keyDrop);
            context.waitTicks(4);
            check(context.computeOnClient(mc -> mc.player.getMainHandItem().isEmpty()), "the second press drops it");
            hold("dirt 4");
            context.getInput().pressKey(options -> options.keyDrop);
            context.waitTicks(4);
            check(context.computeOnClient(mc -> mc.player.getMainHandItem().getCount()) == 3, "dirt drops at once");
            run("kill @e[type=item]");
            hold("air");

            run("execute as @p at @s run summon wolf 0.5 -60 2.3 {NoAI:1b,Tags:[\"dog\"]}");
            run("data modify entity @e[tag=dog,limit=1] Owner set from entity @p UUID");
            context.waitTicks(10);
            run("tp @p 0.5 -60 0.5 0 25");
            context.waitTicks(5);
            float full = health("dog");
            attack();
            check(full > 0 && health("dog") == full, "the first hit on a pet is held back (" + full + ")");
            check(asking(Guard.PETS), "the pet prompt is shown");
            context.takeScreenshot("oopsie_pet");
            pause();
            attack();
            for (int i = 0; i < 40 && health("dog") >= full; i++) {
                context.waitTick();
            }
            check(health("dog") < full, "a deliberate second hit lands");
            run("kill @e[tag=dog]");
            context.waitTicks(25);

            run("summon villager 0.5 -60 2.3 {NoAI:1b,Tags:[\"guy\"]}");
            context.waitTicks(10);
            float guy = health("guy");
            for (int i = 0; i < 8; i++) {
                context.getInput().pressKey(options -> options.keyAttack);
                context.waitTicks(3);
            }
            check(guy > 0 && health("guy") == guy, "spam clicking never hits a villager");
            run("kill @e[tag=guy]");
            context.waitTicks(25);
            run("summon zombie 0.5 -60 2.3 {NoAI:1b,Tags:[\"foe\"],CustomName:\"Bob\"}");
            context.waitTicks(10);
            float foe = health("foe");
            context.runOnClient(mc -> Gate.clear());
            attack();
            for (int i = 0; i < 40 && health("foe") >= foe; i++) {
                context.waitTick();
            }
            check(!context.computeOnClient(mc -> Gate.prompt() != null), "no prompt for a monster");
            check(foe > 0 && health("foe") < foe, "monsters can be hit at once, named or not");
            run("kill @e[tag=foe]");
            context.waitTicks(30);

            run("gamemode creative @p");
            hold("iron_axe");
            run("tp @p 0.5 -60 0.5 0 5");
            context.waitTicks(5);
            target("oak_log");
            use();
            check(at(TARGET) == Blocks.STRIPPED_OAK_LOG, "creative mode is left alone");
            run("gamemode survival @p");
            target("oak_log");
            context.runOnClient(mc -> Config.get().enabled = false);
            use();
            check(at(TARGET) == Blocks.STRIPPED_OAK_LOG, "switched off means off");
            context.runOnClient(mc -> Config.get().enabled = true);

            run("effect give @p slow_falling infinite 0 true");
            run("effect give @p fire_resistance infinite 0 true");
            run("execute in minecraft:the_nether run tp @p 0.5 100 0.5 0 38");
            context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER);
            world.getConnection().waitForChunksRender();
            run("execute in minecraft:the_nether run fill -3 99 -3 3 99 5 stone");
            run("execute in minecraft:the_nether run fill -3 100 -3 3 103 5 air");
            run("execute in minecraft:the_nether run setblock 0 100 2 red_bed[facing=south,part=foot]");
            run("execute in minecraft:the_nether run setblock 0 100 3 red_bed[facing=south,part=head]");
            run("execute in minecraft:the_nether run tp @p 0.5 100 0.5 0 38");
            hold("air");
            context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER);
            world.getConnection().waitForChunksRender();
            context.waitTicks(20);
            use();
            check(asking(Guard.EXPLOSIVE_BED), "a bed in the Nether asks first");
            check(world.getServer().computeOnServer(s -> s.getLevel(Level.NETHER).getBlockState(new BlockPos(0, 100, 2)).getBlock() instanceof BedBlock),
                    "the bed did not explode");
            context.takeScreenshot("oopsie_bed");

            context.setScreen(() -> new SettingsScreen(null));
            context.waitTicks(3);
            context.takeScreenshot("oopsie_settings");
            context.setScreen(() -> null);
        }

        context.waitTicks(5);
        if (!failures.isEmpty()) {
            throw new AssertionError("failed: " + failures);
        }
        LOG.info("all checks passed");
    }
}
