package com.jjk;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.Map;

public final class JjkItems {
    private JjkItems() {}

    public static final Map<Technique, JjkArmorItem[]> ARMOR = new EnumMap<>(Technique.class);

    public static void register() {
        ArmorItem.Type[] types = {
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
        };
        String[] names = {"helmet", "chestplate", "leggings", "boots"};

        for (Technique t : Technique.values()) {
            JjkArmorMaterial mat = new JjkArmorMaterial(Jjk.ID + ":" + t.id);
            JjkArmorItem[] items = new JjkArmorItem[4];
            for (int i = 0; i < 4; i++) {
                items[i] = Registry.register(Registries.ITEM,
                    new Identifier(Jjk.ID, t.id + "_" + names[i]),
                    new JjkArmorItem(mat, types[i], t, new FabricItemSettings()));
            }
            ARMOR.put(t, items);
        }

        Registry.register(Registries.ITEM_GROUP, new Identifier(Jjk.ID, "main"),
            FabricItemGroup.builder()
                .icon(() -> new ItemStack(ARMOR.get(Technique.GOJO)[0]))
                .displayName(Text.translatable("itemGroup.jjk.main"))
                .entries((ctx, entries) -> {
                    for (JjkArmorItem[] arr : ARMOR.values()) {
                        for (JjkArmorItem it : arr) entries.add(it);
                    }
                })
                .build());
    }

    /** Если на игроке полный комплект одного персонажа — возвращает его технику, иначе null. */
    public static Technique fullSet(ServerPlayerEntity p) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        Technique found = null;
        for (EquipmentSlot s : slots) {
            ItemStack st = p.getEquippedStack(s);
            if (!(st.getItem() instanceof JjkArmorItem a)) return null;
            if (found == null) found = a.technique;
            else if (found != a.technique) return null;
        }
        return found;
    }
}
