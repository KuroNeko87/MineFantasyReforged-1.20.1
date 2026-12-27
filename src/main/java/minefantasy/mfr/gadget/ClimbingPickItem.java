/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gadget;

import minefantasy.mfr.stamina.Stamina;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Climbing pick (1.12.2 ItemClimbingPick): an iron pickaxe that, held against a wall you're standing at, lets you
 * climb it. Hold right-click on the wall: you go up, or down while sneaking, for as long as your stamina lasts,
 * and you don't fall while you hang on. Looking away from the block you grabbed lets go.
 */
public class ClimbingPickItem extends PickaxeItem {

	private static final String HELD = "MF_HeldPos";

	public ClimbingPickItem(Tier tier, Properties properties)
	{
		super(tier, 1, -2.8F, properties);
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		return ToolHelper.applyQuality(stack, super.getMaxDamage(stack));
	}

	/** The wall block looked at, if it's a solid full block close enough to hang from */
	private static BlockPos findWall(Level level, Player player)
	{
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
		if (hit.getType() != HitResult.Type.BLOCK)
			return null;
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		double horizontal = new Vec3(pos.getX() + 0.5D, player.getY(), pos.getZ() + 0.5D).distanceTo(player.position());
		if (player.getY() < pos.getY() + 2.8D && player.getY() > pos.getY() - 3D && horizontal < 1D && player.fallDistance < 5F
				&& state.isCollisionShapeFullBlock(level, pos))
			return pos;
		return null;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (player.isUsingItem() || !Stamina.isAny(player))
			return InteractionResultHolder.pass(stack);
		BlockPos wall = findWall(level, player);
		if (wall == null)
			return InteractionResultHolder.pass(stack);
		stack.getOrCreateTag().putLong(HELD, wall.asLong());
		player.startUsingItem(hand);
		if (!level.isClientSide)
			stack.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(hand));
		player.playSound(SoundEvents.SHEEP_SHEAR, 1F, 2F);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining)
	{
		if (!(user instanceof Player player))
			return;
		float cost = 0.5F;
		BlockPos wall = findWall(level, player);
		CompoundTag tag = stack.getTag();
		if (wall == null || tag == null || tag.getLong(HELD) != wall.asLong())
		{
			player.stopUsingItem();
			return;
		}
		player.fallDistance = 0F;
		Vec3 motion = player.getDeltaMovement();
		if (!player.isShiftKeyDown() && player.getY() < wall.getY() + 3)
			player.setDeltaMovement(motion.x, 0.05D, motion.z);
		else if (player.isShiftKeyDown() && player.getY() > wall.getY() - 2)
		{
			player.setDeltaMovement(motion.x, -0.05D, motion.z);
			cost *= 0.75F;
		}
		else
		{
			player.setDeltaMovement(motion.x, 0D, motion.z);
			cost *= 0.5F;
		}
		if (!level.isClientSide && !Stamina.tryAbility(player, cost, true, true, false, true))
			player.stopUsingItem();
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack)
	{
		return UseAnim.BOW;
	}

	@Override
	public int getUseDuration(ItemStack stack)
	{
		return 72000;
	}
}
