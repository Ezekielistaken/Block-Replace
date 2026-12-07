package com.blockreplace;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Fully enchanted netherite kit. */
final class GodKit {
    private static Registry<Enchantment> reg;

    private static ItemStack e(ItemStack s, RegistryKey<Enchantment> k, int lvl) {
        s.addEnchantment(reg.entryOf(k), lvl);
        return s;
    }

    private static ItemStack armor(net.minecraft.item.Item item) {
        ItemStack s = new ItemStack(item);
        e(s, Enchantments.PROTECTION, 4); e(s, Enchantments.UNBREAKING, 3); e(s, Enchantments.MENDING, 1);
        return s;
    }

    static void give(ServerPlayerEntity p) {
        reg = p.getServerWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT);

        ItemStack helmet = e(e(armor(Items.NETHERITE_HELMET), Enchantments.RESPIRATION, 3), Enchantments.AQUA_AFFINITY, 1);
        ItemStack chest  = e(armor(Items.NETHERITE_CHESTPLATE), Enchantments.THORNS, 3);
        ItemStack legs   = e(armor(Items.NETHERITE_LEGGINGS), Enchantments.SWIFT_SNEAK, 3);
        ItemStack boots  = e(e(e(armor(Items.NETHERITE_BOOTS), Enchantments.FEATHER_FALLING, 4),
                                 Enchantments.DEPTH_STRIDER, 3), Enchantments.SOUL_SPEED, 3);

        // Swap armor in (old armor goes back to the inventory)
        equip(p, EquipmentSlot.HEAD, helmet); equip(p, EquipmentSlot.CHEST, chest);
        equip(p, EquipmentSlot.LEGS, legs);   equip(p, EquipmentSlot.FEET, boots);

        ItemStack sword = e(e(e(e(e(e(new ItemStack(Items.NETHERITE_SWORD),
            Enchantments.SHARPNESS, 5), Enchantments.LOOTING, 3), Enchantments.FIRE_ASPECT, 2),
            Enchantments.SWEEPING_EDGE, 3), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack pick = e(e(e(e(new ItemStack(Items.NETHERITE_PICKAXE),
            Enchantments.EFFICIENCY, 5), Enchantments.FORTUNE, 3), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack axe = e(e(e(e(new ItemStack(Items.NETHERITE_AXE),
            Enchantments.EFFICIENCY, 5), Enchantments.SHARPNESS, 5), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack shovel = e(e(e(new ItemStack(Items.NETHERITE_SHOVEL),
            Enchantments.EFFICIENCY, 5), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack hoe = e(e(e(e(new ItemStack(Items.NETHERITE_HOE),
            Enchantments.EFFICIENCY, 5), Enchantments.FORTUNE, 3), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack bow = e(e(e(e(e(e(new ItemStack(Items.BOW),
            Enchantments.POWER, 5), Enchantments.PUNCH, 2), Enchantments.FLAME, 1),
            Enchantments.INFINITY, 1), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack trident = e(e(e(e(new ItemStack(Items.TRIDENT),
            Enchantments.IMPALING, 5), Enchantments.LOYALTY, 3), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack elytra = e(e(new ItemStack(Items.ELYTRA), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);
        ItemStack shield = e(e(new ItemStack(Items.SHIELD), Enchantments.UNBREAKING, 3), Enchantments.MENDING, 1);

        ItemStack rockets = new ItemStack(Items.FIREWORK_ROCKET, 64);
        rockets.set(DataComponentTypes.FIREWORKS, new FireworksComponent(3, List.of()));

        for (ItemStack s : new ItemStack[] {
                sword, pick, axe, shovel, bow, new ItemStack(Items.ARROW, 1), shield, trident, hoe, elytra, rockets,
                new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 64), new ItemStack(Items.GOLDEN_CARROT, 64),
                new ItemStack(Items.COOKED_BEEF, 64), new ItemStack(Items.ENDER_PEARL, 16),
                new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.TOTEM_OF_UNDYING) }) {
            p.getInventory().offerOrDrop(s);
        }
        Vec3d pos = p.getPos();
        NukeCutscene.sound(p.getServerWorld(), pos, "item.totem.use", 1f, 1f);
        NukeCutscene.sound(p.getServerWorld(), pos, "entity.player.levelup", 1f, 1f);
    }

    private static void equip(ServerPlayerEntity p, EquipmentSlot slot, ItemStack s) {
        ItemStack old = p.getEquippedStack(slot);
        if (!old.isEmpty()) p.getInventory().offerOrDrop(old.copy());
        p.equipStack(slot, s);
    }
}
