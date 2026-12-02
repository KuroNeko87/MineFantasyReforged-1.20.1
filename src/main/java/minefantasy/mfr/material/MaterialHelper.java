/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.material;

import minefantasy.mfr.config.MFRConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.util.List;

/**
 * Material NBT helpers (1.12.2 CustomToolHelper + the NBT half of CustomMaterialRegistry).
 * NBT layout is unchanged from 1.12.2: {@code {mf_custom_materials:{main_material:"steel", haft_material:"oak_wood"}}}
 */
public final class MaterialHelper {

	public static final String NBT_BASE = "mf_custom_materials";
	public static final String SLOT_MAIN = "main_material";
	public static final String SLOT_HAFT = "haft_material";
	public static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("#.##");

	private MaterialHelper() {}

	// ------------------------------------------------------------------ NBT

	@Nullable
	private static CompoundTag getTag(ItemStack stack, boolean create)
	{
		if (stack.isEmpty())
			return null;
		if (create)
			return stack.getOrCreateTagElement(NBT_BASE);
		CompoundTag root = stack.getTag();
		return root != null && root.contains(NBT_BASE, 10) ? root.getCompound(NBT_BASE) : null;
	}

	public static ItemStack setMaterial(ItemStack stack, String slot, @Nullable String material)
	{
		if (material != null && !material.isEmpty())
			getTag(stack, true).putString(slot, material.toLowerCase());
		return stack;
	}

	public static ItemStack setMaterial(ItemStack stack, String slot, @Nullable CustomMaterial material)
	{
		return material == null || material == CustomMaterialRegistry.NONE ? stack : setMaterial(stack, slot, material.getName());
	}

	public static CustomMaterial getMaterial(ItemStack stack, String slot)
	{
		CompoundTag tag = getTag(stack, false);
		return tag != null && tag.contains(slot, 8) ? CustomMaterialRegistry.getMaterial(tag.getString(slot)) : CustomMaterialRegistry.NONE;
	}

	public static CustomMaterial getMain(ItemStack stack)
	{
		return getMaterial(stack, SLOT_MAIN);
	}

	public static CustomMaterial getHaft(ItemStack stack)
	{
		return getMaterial(stack, SLOT_HAFT);
	}

	public static ItemStack construct(Item item, String main)
	{
		return setMaterial(new ItemStack(item), SLOT_MAIN, main);
	}

	public static ItemStack construct(Item item, String main, @Nullable String haft)
	{
		ItemStack stack = construct(item, main);
		return setMaterial(stack, SLOT_HAFT, haft);
	}

	public static ItemStack construct(Item item, CustomMaterial main, int count)
	{
		ItemStack stack = setMaterial(new ItemStack(item, count), SLOT_MAIN, main);
		return stack;
	}

	// ------------------------------------------------------------------ recipes

	/** 1.12.2 doesMainMatchForRecipe/doesHaftMatchForRecipe: a recipe item without a material accepts any material */
	public static boolean materialsMatch(ItemStack recipeItem, ItemStack input)
	{
		return slotMatches(recipeItem, input, SLOT_MAIN) && slotMatches(recipeItem, input, SLOT_HAFT);
	}

	private static boolean slotMatches(ItemStack recipeItem, ItemStack input, String slot)
	{
		CustomMaterial wanted = getMaterial(recipeItem, slot);
		return wanted == CustomMaterialRegistry.NONE || wanted == getMaterial(input, slot);
	}

	// ------------------------------------------------------------------ display

	/** Localized material name, falling back to "Black Steel" from "black_steel" (1.12.2 behaviour) */
	public static Component getMaterialName(CustomMaterial material)
	{
		String name = material == CustomMaterialRegistry.NONE ? "any" : material.getName();
		return Component.translatableWithFallback("material." + name + ".name", splitCapitalize(name));
	}

	/** "%1$s Bar" style name with the main material filled in */
	public static Component getLocalisedName(ItemStack stack, String translationKey)
	{
		return Component.translatable(translationKey, getMaterialName(getMain(stack)));
	}

	public static int getColour(ItemStack stack, int layer)
	{
		CustomMaterial material = layer == 0 ? getMain(stack) : layer == 1 ? getHaft(stack) : CustomMaterialRegistry.NONE;
		return material.getColour();
	}

	/** Item rarity from the main material, one step higher when enchanted (1.12.2 getRarity) */
	public static Rarity getRarity(ItemStack stack, MFRRarity base)
	{
		CustomMaterial material = getMain(stack);
		MFRRarity rarity = material != CustomMaterialRegistry.NONE ? material.getRarity() : base;
		if (stack.isEnchanted())
		{
			if (rarity == MFRRarity.POOR)
				rarity = MFRRarity.COMMON;
			rarity = rarity.next();
		}
		return rarity.toVanilla();
	}

	public static float getWeightModifier(ItemStack stack, float base)
	{
		CustomMaterial metal = getMain(stack);
		CustomMaterial wood = getHaft(stack);
		if (metal != CustomMaterialRegistry.NONE)
			base = (metal.getDensity() / 2.5F) * base;
		if (wood != CustomMaterialRegistry.NONE)
			base += wood.getDensity() / 2.5F;
		return base;
	}

	public static Component getWeightString(float mass)
	{
		String key = "attribute.weightKg.name";
		if (mass > 0 && mass < 1F)
		{
			key = "attribute.weightg.name";
			mass = (int) (mass * 1000F);
		}
		else if (mass > 1000)
		{
			key = "attribute.weightt.name";
			mass = (int) (mass / 1000F);
		}
		return Component.translatable(key, DECIMAL_FORMAT.format(mass)).withStyle(ChatFormatting.GRAY);
	}

	/** Tier, weight and workable temperature lines (1.12.2 addComponentString) */
	public static void addComponentLines(List<Component> tooltip, CustomMaterial material, float units)
	{
		if (material != CustomMaterialRegistry.NONE)
			tooltip.add(material.getMaterialString().copy().withStyle(ChatFormatting.GOLD));
		float mass = material.getDensity() * units;
		if (mass > 0 && MFRConfig.showWeight())
			tooltip.add(getWeightString(mass));
		if (material.isHeatable())
		{
			int[] stats = material.getHeatableStats();
			tooltip.add(Component.translatable("materialtype.workable.name", stats[0], stats[1]).withStyle(ChatFormatting.GRAY));
		}
	}

	/** black_steel -> Black Steel */
	public static String splitCapitalize(String snake)
	{
		StringBuilder builder = new StringBuilder();
		for (String part : snake.split("_"))
		{
			if (part.isEmpty())
				continue;
			if (!builder.isEmpty())
				builder.append(' ');
			builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return builder.toString();
	}
}
