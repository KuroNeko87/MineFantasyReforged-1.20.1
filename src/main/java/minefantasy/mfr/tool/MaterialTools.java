/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

import java.util.List;
import java.util.function.Consumer;

/**
 * Shared material maths for forged tools and weapons (1.12.2 CustomToolHelper): durability from the head and haft,
 * dig speed and attack damage from the head's sharpness, harvest level from its tier, names and creative variants.
 */
public final class MaterialTools {

	private MaterialTools() {}

	public static boolean isCustom(ItemStack stack)
	{
		return MaterialHelper.getMain(stack) != CustomMaterialRegistry.NONE;
	}

	/** Head durability x 100 plus the haft's, else the item's own; then quality (1.12.2 getMaxDamage) */
	public static int getMaxDamage(ItemStack stack, int base)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		CustomMaterial haft = MaterialHelper.getHaft(stack);
		int durability = base;
		if (main != CustomMaterialRegistry.NONE)
			durability = (int) (main.getDurability() * 100);
		if (haft != CustomMaterialRegistry.NONE)
			durability += (int) (haft.getDurability() * 100);
		return ToolHelper.applyQuality(stack, durability);
	}

	/** Metal head sharpness, else the fixed value (1.12.2 getMeleeDamage) */
	public static float getSharpness(ItemStack stack, float fallback)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		return main != CustomMaterialRegistry.NONE ? main.getSharpness() : fallback;
	}

	/** 2 + 2 x sharpness for forged tools, else the base speed; with quality; times the tool's modifier */
	public static float getDigSpeed(ItemStack stack, float base, float modifier)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		float value = main != CustomMaterialRegistry.NONE ? 2F + main.getSharpness() * 2F : base;
		return ToolHelper.applyQuality(stack, value) * modifier;
	}

	/** Harvest level from the head's tier: tier 0 is stone level, 1-2 iron, then the tier itself (1.12.2 getHarvestLevel) */
	public static int getHarvestLevel(ItemStack stack, int fallback)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		if (main == CustomMaterialRegistry.NONE)
			return fallback;
		if (main.getTier() <= 0)
			return 1;
		if (main.getTier() <= 2)
			return 2;
		return main.getTier();
	}

	/** The vanilla harvest level a block needs: 0 none, 1 stone, 2 iron, 3 diamond, 4 netherite */
	public static int getRequiredLevel(BlockState state)
	{
		if (state.is(Tags.Blocks.NEEDS_NETHERITE_TOOL))
			return 4;
		if (state.is(BlockTags.NEEDS_DIAMOND_TOOL))
			return 3;
		if (state.is(BlockTags.NEEDS_IRON_TOOL))
			return 2;
		if (state.is(BlockTags.NEEDS_STONE_TOOL))
			return 1;
		return 0;
	}

	public static boolean canHarvest(ItemStack stack, BlockState state, TagKey<Block> mineable, int fallbackLevel)
	{
		return state.is(mineable) && getHarvestLevel(stack, fallbackLevel) >= getRequiredLevel(state);
	}

	public static int getEnchantability(ItemStack stack, int fallback)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		return main != CustomMaterialRegistry.NONE ? main.getEnchantability() : fallback;
	}

	/** One stack per metal with an ingredient, oak hafted (1.12.2 constructWithDefaultWood) */
	public static void fillMetalVariants(Item item, boolean haft, Consumer<ItemStack> output)
	{
		for (CustomMaterial material : CustomMaterialRegistry.getList(CustomMaterialType.METAL_MATERIAL))
		{
			if (material.getIngredient().isEmpty())
				continue;
			ItemStack stack = MaterialHelper.construct(item, material.getName());
			if (haft)
				MaterialHelper.setMaterial(stack, MaterialHelper.SLOT_HAFT, "oak_wood");
			output.accept(stack);
		}
	}

	/** Haft line and the crafting quality lines */
	public static void addTooltip(ItemStack stack, List<Component> tooltip)
	{
		CustomMaterial haft = MaterialHelper.getHaft(stack);
		if (haft != CustomMaterialRegistry.NONE)
			tooltip.add(Component.translatable("item.minefantasyreforged.mod_haft", MaterialHelper.getMaterialName(haft))
					.withStyle(ChatFormatting.GOLD));
		ToolHelper.addCraftLines(stack, tooltip);
	}
}
