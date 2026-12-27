/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.heating.Quenching;
import minefantasy.mfr.init.MFRItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.List;

/**
 * An ingot mould full of metal poured from a crucible (1.12.2 ItemFilledMould). Right-click water to cool it: out
 * drops the ingot and the empty mould.
 */
public class FilledMouldItem extends Item {

	public static final String HELD_TAG = "MF_HeldItem";

	public FilledMouldItem(Properties properties)
	{
		super(properties.stacksTo(1));
	}

	public static ItemStack create(ItemStack fill)
	{
		ItemStack mould = new ItemStack(MFRItems.INGOT_MOULD_FILLED.get());
		mould.getOrCreateTag().put(HELD_TAG, fill.save(new net.minecraft.nbt.CompoundTag()));
		return mould;
	}

	public static ItemStack getContents(ItemStack mould)
	{
		return mould.hasTag() && mould.getTag().contains(HELD_TAG) ? ItemStack.of(mould.getTag().getCompound(HELD_TAG)) : ItemStack.EMPTY;
	}

	@Override
	public Component getName(ItemStack stack)
	{
		ItemStack contents = getContents(stack);
		return contents.isEmpty() ? super.getName(stack) : Component.translatable(getDescriptionId(stack)).append(" (")
				.append(contents.getHoverName()).append(")");
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		ItemStack contents = getContents(stack);
		if (!contents.isEmpty())
			tooltip.add(contents.getHoverName().copy().withStyle(ChatFormatting.GRAY));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK)
			return InteractionResultHolder.pass(stack);
		BlockPos pos = hit.getBlockPos();
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack) || !Quenching.isWaterSource(level, pos))
			return InteractionResultHolder.pass(stack);
		ItemStack contents = getContents(stack);
		if (contents.isEmpty())
			return InteractionResultHolder.pass(stack);
		level.playSound(player, pos, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1F, 1F);
		level.playSound(player, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 2F, 0.5F);
		for (int i = 0; i < 5; i++)
			level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0.065, 0);
		if (!level.isClientSide)
		{
			BlockPos above = pos.above();
			boolean open = !level.getBlockState(above).isSolid();
			double x = open ? above.getX() + 0.5 : player.getX();
			double y = open ? above.getY() + 0.2 : player.getY();
			double z = open ? above.getZ() + 0.5 : player.getZ();
			Containers.dropItemStack(level, x, y, z, contents);
			Containers.dropItemStack(level, x, y, z, new ItemStack(MFRItems.INGOT_MOULD.get()));
		}
		stack.shrink(1);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
