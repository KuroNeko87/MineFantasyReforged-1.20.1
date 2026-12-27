/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.tool.CrafterToolItem;
import minefantasy.mfr.tool.Tool;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Tongs (1.12.2 ItemTongs + TongsHelper): pick up hot items from forges, anvils and the ground, put them back on a
 * forge or anvil, and quench them in a trough or water. NBT keys "Held"/"Saved" are the 1.12.2 ones.
 */
public class TongsItem extends CrafterToolItem {

	private static final String HELD = "Held";
	private static final String SAVED = "Saved";

	public TongsItem(Properties properties, CustomMaterialType mainType, int fixedTier, MFRRarity rarity)
	{
		super(properties, Tool.OTHER, mainType, false, Efficiency.SHARPNESS, fixedTier, 2F, 0F, 0F, rarity);
	}

	public static ItemStack getHeld(ItemStack tongs)
	{
		CompoundTag tag = tongs.getTag();
		if (tag == null || !tag.getBoolean(HELD) || !tag.contains(SAVED, 10))
			return ItemStack.EMPTY;
		return ItemStack.of(tag.getCompound(SAVED));
	}

	public static boolean hasHeld(ItemStack tongs)
	{
		return !getHeld(tongs).isEmpty();
	}

	/** Picks up a hot item; block items can't be held */
	public static boolean trySetHeld(ItemStack tongs, ItemStack item)
	{
		if (item.isEmpty() || !Heatable.isHot(item) || hasHeld(tongs))
			return false;
		CompoundTag tag = tongs.getOrCreateTag();
		tag.putBoolean(HELD, true);
		tag.put(SAVED, item.save(new CompoundTag()));
		return true;
	}

	/** Empties the tongs, costing a point of durability */
	public static void clearHeld(ItemStack tongs, LivingEntity user)
	{
		CompoundTag tag = tongs.getTag();
		if (tag != null)
		{
			tag.putBoolean(HELD, false);
			tag.remove(SAVED);
		}
		tongs.hurtAndBreak(1, user, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
	}

	/** Quench the held item in a trough or water; it drops on the block (1.12.2 onItemRightClick) */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack tongs = player.getItemInHand(hand);
		ItemStack held = getHeld(tongs);
		if (held.isEmpty())
			return InteractionResultHolder.pass(tongs);
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK)
			return InteractionResultHolder.pass(tongs);
		BlockPos pos = hit.getBlockPos();
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), tongs))
			return InteractionResultHolder.pass(tongs);
		if (level.isClientSide)
			return Quenching.isWaterSource(level, pos) ? InteractionResultHolder.success(tongs) : InteractionResultHolder.pass(tongs);
		float water = Quenching.useWaterSource(level, pos);
		if (water < 0)
			return InteractionResultHolder.pass(tongs);
		Quenching.effects(level, pos);
		ItemStack cooled = Heatable.quench(held, water);
		ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, cooled, 0, 0, 0);
		drop.setPickUpDelay(20);
		level.addFreshEntity(drop);
		clearHeld(tongs, player);
		return InteractionResultHolder.consume(tongs);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		ItemStack held = getHeld(stack);
		if (!held.isEmpty())
			tooltip.add(held.getHoverName());
		super.appendHoverText(stack, level, tooltip, flag);
	}

	@Override
	public boolean isFoil(ItemStack stack)
	{
		return hasHeld(stack) || super.isFoil(stack);
	}
}
