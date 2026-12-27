/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.archery.ArrowType;
import minefantasy.mfr.archery.MFRArrowEntity;
import minefantasy.mfr.archery.MFRArrowItem;
import minefantasy.mfr.material.CustomMaterialType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.List;
import java.util.function.Consumer;

/**
 * Bomb arrow or explosive quarrel (1.12.2 ItemExplodingArrow, ItemExplodingBolt): a casing on a shaft with powder and
 * a filling, made at the bomb bench. It bursts on whatever it hits with half a bomb's charge.
 */
public class ExplodingArrowItem extends MFRArrowItem {

	private static final DecimalFormat FORMAT = new DecimalFormat("#.##");

	public ExplodingArrowItem(Properties properties, ArrowType type)
	{
		super(properties, type);
	}

	public ItemStack create(Explosive.Powder powder, Explosive.Filling filling)
	{
		ItemStack stack = new ItemStack(this);
		stack.getOrCreateTag().putString(Explosive.POWDER, powder.name);
		stack.getOrCreateTag().putString(Explosive.FILLING, filling.name);
		return stack;
	}

	@Override
	public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter)
	{
		AbstractArrow arrow = super.createArrow(level, stack, shooter);
		if (arrow instanceof MFRArrowEntity mfrArrow)
			mfrArrow.setExplosive(Explosive.of(stack));
		return arrow;
	}

	@Override
	public Component getName(ItemStack stack)
	{
		return Component.translatable(getDescriptionId(stack));
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return Rarity.UNCOMMON;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		Explosive explosive = Explosive.of(stack);
		tooltip.add(Component.translatable("item.minefantasyreforged.bomb_" + explosive.filling().name).withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("bomb.powder." + explosive.powder().name + ".name"));
		tooltip.add(Component.empty());
		tooltip.add(Component.translatable("bomb.damage.name").append(": " + (int) explosive.getArrowDamage()));
		tooltip.add(Component.translatable("bomb.range.metric.name", FORMAT.format(explosive.getArrowRange())));
	}

	@Override
	public CustomMaterialType getMaterialType()
	{
		return CustomMaterialType.NONE;
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		for (Explosive.Powder powder : Explosive.Powder.values())
			for (Explosive.Filling filling : Explosive.Filling.values())
				output.accept(create(powder, filling));
	}
}
