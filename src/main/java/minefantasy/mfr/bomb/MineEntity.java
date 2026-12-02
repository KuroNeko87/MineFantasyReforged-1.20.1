/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.init.MFRItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A laid mine (1.12.2 EntityMine): it arms after two seconds, then anything alive that comes within its trigger
 * range sets it off half a second later. Sneak-right-click it once it has settled to pick it back up.
 */
public class MineEntity extends ExplosiveEntity {

	public static final float THROW_FORCE = 0.5F;
	private static final int ARMING_TIME = 40;

	public MineEntity(EntityType<? extends MineEntity> type, Level level)
	{
		super(type, level);
	}

	public MineEntity(Level level, LivingEntity thrower, ItemStack mine)
	{
		super(MFREntities.MINE.get(), level);
		setItem(mine);
		fuse = ARMING_TIME;
		throwFrom(thrower, THROW_FORCE);
	}

	public MineEntity(Level level, double x, double y, double z, ItemStack mine)
	{
		super(MFREntities.MINE.get(), level);
		setItem(mine);
		fuse = ARMING_TIME;
		setPos(x, y, z);
	}

	/** Detection radius: the blast radius less a block and a half, at least a block */
	private double getTriggerRange()
	{
		return Math.max(1D, getExplosive().getRange() - 1.5D);
	}

	@Override
	public void tick()
	{
		super.tick();
		moveWithWeight(0D);
		if (fuse > 0)
			fuse--;
		if (fuse == 0 && tickCount % 5 == 0 && !level().isClientSide)
		{
			double range = getTriggerRange();
			boolean near = !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range * 2D, range, range * 2D),
					entity -> entity.isAlive() && !entity.isSpectator() && entity.distanceTo(this) < range).isEmpty();
			if (near)
			{
				level().playSound(null, getX(), getY(), getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1F, 0.75F);
				fuse = -1;
			}
		}
		if (fuse < 0 && --fuse < -10 && !level().isClientSide)
		{
			Explosive explosive = getExplosive();
			Blast.explode(level(), this, getOwner(), position(), explosive.getDamage(), explosive.getRange(), explosive.filling(),
					explosive.casing() != Explosive.Casing.OBSIDIAN, null, null);
			discard();
		}
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand)
	{
		if (tickCount <= 20 || !player.isShiftKeyDown() || fuse < 0)
			return InteractionResult.PASS;
		if (!level().isClientSide)
		{
			ItemStack mine = getItem().isEmpty() ? new ItemStack(MFRItems.MINE_CUSTOM.get()) : getItem().copy();
			if (!player.getInventory().add(mine))
				spawnAtLocation(mine, 0F);
			discard();
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}
}
