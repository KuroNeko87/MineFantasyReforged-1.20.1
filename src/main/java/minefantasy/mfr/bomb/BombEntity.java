/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.init.MFREntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A lit bomb (1.12.2 EntityBomb): it flies, falls by its casing's weight, stops dead against anything it hits
 * and goes off when its fuse runs out. Sticky bombs latch on to the first creature they touch, which takes half
 * again the damage, and their fuse restarts.
 */
public class BombEntity extends ExplosiveEntity {

	public static final float THROW_FORCE = 1.5F;

	public BombEntity(EntityType<? extends BombEntity> type, Level level)
	{
		super(type, level);
	}

	public BombEntity(Level level, LivingEntity thrower, ItemStack bomb)
	{
		super(MFREntities.BOMB.get(), level);
		setItem(bomb);
		fuse = getExplosive().getFuseTime();
		throwFrom(thrower, THROW_FORCE);
	}

	/** Dispensed (1.12.2 ItemBomb.doDispense) */
	public BombEntity(Level level, double x, double y, double z, ItemStack bomb)
	{
		super(MFREntities.BOMB.get(), level);
		setItem(bomb);
		fuse = getExplosive().getFuseTime();
		setPos(x, y, z);
	}

	@Override
	public void tick()
	{
		super.tick();
		if (!isPassenger())
		{
			moveWithWeight(0.75D);
			List<Entity> touching = level().getEntities(this, getBoundingBox(), entity -> entity != getOwner() && !(entity instanceof ExplosiveEntity));
			if (!touching.isEmpty())
			{
				if (getExplosive().sticky() && !level().isClientSide && touching.get(0) instanceof LivingEntity target && !target.isVehicle())
				{
					startRiding(target, true);
					fuse = getExplosive().getFuseTime();
				}
				setDeltaMovement(0D, getDeltaMovement().y, 0D);
			}
		}
		if (level().isClientSide)
		{
			level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.125D, getZ(), 0D, 0D, 0D);
			level().addParticle(ParticleTypes.FLAME, getX(), getY() + 0.125D, getZ(), 0D, 0D, 0D);
		}
		else if (fuse-- <= 0)
		{
			Explosive explosive = getExplosive();
			Blast.explode(level(), this, getOwner(), position(), explosive.getDamage(), explosive.getRange(), explosive.filling(),
					explosive.casing() != Explosive.Casing.OBSIDIAN, getVehicle(), null);
			discard();
		}
	}
}
