package com.jjk;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class JjkArmorItem extends ArmorItem {
    public final Technique technique;

    public JjkArmorItem(ArmorMaterial material, ArmorItem.Type type, Technique technique, Settings settings) {
        super(material, type, settings);
        this.technique = technique;
    }

    /** Эффект, который даёт полный комплект. */
    public static StatusEffect passive(Technique t) {
        return switch (t) {
            case SUKUNA -> StatusEffects.STRENGTH;
            case GOJO -> StatusEffects.SPEED;
            case MEGUMI -> StatusEffects.JUMP_BOOST;
            case INUMAKI -> StatusEffects.NIGHT_VISION;
            case TODO -> StatusEffects.RESISTANCE;
            case NANAMI -> StatusEffects.HASTE;
        };
    }

    public static String passiveName(Technique t) {
        return switch (t) {
            case SUKUNA -> "Сила";
            case GOJO -> "Скорость";
            case MEGUMI -> "Прыгучесть";
            case INUMAKI -> "Ночное зрение";
            case TODO -> "Сопротивление урону";
            case NANAMI -> "Спешка";
        };
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("§6Комплект: " + technique.title.split(" — ")[0]));
        tooltip.add(Text.literal("§7Полный комплект даёт:"));
        tooltip.add(Text.literal("§9 • проклятая энергия восстанавливается в 2,5 раза быстрее"));
        tooltip.add(Text.literal("§9 • перезарядки способностей −25%"));
        tooltip.add(Text.literal("§9 • эффект: " + passiveName(technique)));
    }
}
