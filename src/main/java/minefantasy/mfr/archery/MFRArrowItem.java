/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.archery;

import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.tool.MaterialTools;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.List;
import java.util.function.Consumer;

/**
 * A forged arrow or crossbow bolt (1.12.2 ItemArrowMFR): the head's metal sets its damage, weight and how often it
 * breaks. Arrows sit in the {@code minecraft:arrows} tag, so vanilla bows shoot them too; bolts are only for crossbows.
 */
public class MFRArrowItem extends ArrowItem implements IMaterialItem {

	private static final DecimalFormat FORMAT = new DecimalFormat("#.##");
	/** 1.12.2 measured arrow durability against the wooden tool material */
	private static final int WOOD_USES = 59;

	private final ArrowType type;

	public MFRArrowItem(Properties properties, ArrowType type)
	{
		super(properties);
		this.type = type;
	}

	public ArrowType getArrowType()
	{
		return type;
	}

	/** (4 + the head's sharpness) x the design's damage (1.12.2 getDamageModifier) */
	public float getArrowDamage(ItemStack stack)
	{
		return (4F + MaterialTools.getSharpness(stack, 3F * type.getDamage())) * type.getDamage();
	}

	/** How much harder gravity pulls it than a vanilla arrow (1.12.2 getGravityModifier) */
	public float getGravity(ItemStack stack)
	{
		return MaterialHelper.getWeightModifier(stack, type.getWeight());
	}

	/** Chance to break on hitting a block: tougher heads last longer (1.12.2 getBreakChance) */
	public float getBreakChance(ItemStack stack)
	{
		return 150F / Math.max(1, MaterialTools.getMaxDamage(stack, WOOD_USES));
	}

	@Override
	public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter)
	{
		return new MFRArrowEntity(level, shooter, stack);
	}

	// ------------------------------------------------------------------ IMaterialItem, display

	@Override
	public CustomMaterialType getMaterialType()
	{
		return CustomMaterialType.METAL_MATERIAL;
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		MaterialTools.fillMetalVariants(this, false, output);
	}

	@Override
	public Component getName(ItemStack stack)
	{
		return MaterialHelper.getLocalisedName(stack, getDescriptionId(stack));
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return MaterialHelper.getRarity(stack, MFRRarity.COMMON);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		MaterialTools.addTooltip(stack, tooltip);
		tooltip.add(Component.translatable("attribute.arrowPower.name").append(": " + FORMAT.format(getArrowDamage(stack)))
				.withStyle(ChatFormatting.DARK_GREEN));
	}
}
