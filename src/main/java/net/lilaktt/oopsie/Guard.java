package net.lilaktt.oopsie;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.function.Supplier;

public enum Guard {
    AXE(() -> Items.IRON_AXE),
    SHOVEL(() -> Items.IRON_SHOVEL),
    EXPLOSIVE_BED(() -> Items.RESPAWN_ANCHOR),
    PETS(() -> Items.BONE),
    VILLAGERS(() -> Items.EMERALD),
    NAMED(() -> Items.NAME_TAG),
    DECORATIONS(() -> Items.ITEM_FRAME),
    NEVER_DROPS(() -> Items.BUDDING_AMETHYST),
    SILK_TOUCH(() -> Items.ENDER_CHEST),
    WRONG_TOOL(() -> Items.DIAMOND_ORE),
    VALUABLES(() -> Items.NETHERITE_SWORD),
    GOLDEN_APPLE(() -> Items.ENCHANTED_GOLDEN_APPLE);

    private final Supplier<Item> icon;

    Guard(Supplier<Item> icon) {
        this.icon = icon;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public ItemStack icon() {
        return new ItemStack(icon.get());
    }

    public Component label() {
        return Component.translatable("oopsie.guard." + key());
    }

    public Component tip() {
        return Component.translatable("oopsie.guard." + key() + ".tip");
    }

    public Component ask(Component subject) {
        return Component.translatable("oopsie.ask." + key(), subject);
    }
}
