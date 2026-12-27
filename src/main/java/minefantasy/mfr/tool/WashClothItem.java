/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import minefantasy.mfr.item.MFRItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.function.Consumer;

/**
 * Wash cloth (1.12.2 ItemWashCloth): scrubs a dirty kitchen bench. Each scrub soils it; a fully soiled cloth won't
 * clean anything until it's rinsed in water (right-click water: often washes out half the grime). A fresh, wet cloth
 * cleans twice as well.
 */
public class WashClothItem extends MFRItem implements IToolMFR {

	public static final int MAX_USES = 6;
	private final int tier;

	public WashClothItem(Properties properties, int tier)
	{
		super(properties.durability(MAX_USES + 1));
		this.tier = tier;
	}

	public static boolean canWash(ItemStack stack)
	{
		return stack.getItem() instanceof WashClothItem && stack.getDamageValue() < MAX_USES;
	}

	/** The first half of its uses it's still wet from rinsing (the item model shows it) */
	public static boolean isWet(ItemStack stack)
	{
		return stack.getDamageValue() < MAX_USES / 2;
	}

	@Override
	public Tool getToolType(ItemStack stack)
	{
		return Tool.WASH;
	}

	@Override
	public int getCrafterTier(ItemStack stack)
	{
		return tier;
	}

	@Override
	public float getCrafterEfficiency(ItemStack stack)
	{
		return tier * (isWet(stack) ? 10F : 5F);
	}

	/** It soils, it never wears out */
	@Override
	public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken)
	{
		return Math.max(0, Math.min(amount, MAX_USES - stack.getDamageValue()));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER))
			return InteractionResultHolder.pass(stack);
		level.playSound(player, player.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.125F + level.random.nextFloat() / 4F,
				0.5F + level.random.nextFloat());
		if (!level.isClientSide && level.random.nextInt(10) > 5)
			stack.setDamageValue(Math.max(0, stack.getDamageValue() - MAX_USES / 2));
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repair)
	{
		return false;
	}
}
