/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gadget;

import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.stamina.ArmourLoad;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An open parachute (1.12.2 EntityParachute): its rider drifts down at well under a block a second and steers with
 * the movement keys. On landing it's packed back up into the item. Too much armour (over 100 kg) or flying into a
 * wall tears it apart, leaving its wool and leather strips.
 */
public class ParachuteEntity extends Entity {

	private static final EntityDataAccessor<Integer> HURT_TIME = SynchedEntityData.defineId(ParachuteEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> DAMAGE = SynchedEntityData.defineId(ParachuteEntity.class, EntityDataSerializers.FLOAT);
	private static final float MAX_LOAD = 100F;

	private double speedMultiplier = 0.07D;

	public ParachuteEntity(EntityType<? extends ParachuteEntity> type, Level level)
	{
		super(type, level);
		blocksBuilding = true;
	}

	public ParachuteEntity(Level level, double x, double y, double z)
	{
		this(MFREntities.PARACHUTE.get(), level);
		setPos(x, y, z);
		xo = x;
		yo = y;
		zo = z;
	}

	@Override
	protected void defineSynchedData()
	{
		entityData.define(HURT_TIME, 0);
		entityData.define(DAMAGE, 0F);
	}

	public int getHurtTime()
	{
		return entityData.get(HURT_TIME);
	}

	public float getDamage()
	{
		return entityData.get(DAMAGE);
	}

	@Override
	public boolean isPickable()
	{
		return isAlive();
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source)
	{
		return false;
	}

	@Override
	protected boolean canAddPassenger(Entity passenger)
	{
		return getPassengers().isEmpty();
	}

	@Override
	public double getPassengersRidingOffset()
	{
		return 1D;
	}

	/** Punching it down: creative players at once, others after a few hits, which gives the item back */
	@Override
	public boolean hurt(DamageSource source, float amount)
	{
		if (isInvulnerableTo(source))
			return false;
		if (level().isClientSide || isRemoved())
			return true;
		entityData.set(HURT_TIME, 10);
		entityData.set(DAMAGE, getDamage() + amount * 10F);
		markHurt();
		boolean creative = source.getEntity() instanceof Player player && player.getAbilities().instabuild;
		if (creative || getDamage() > 20F)
		{
			if (!creative)
				spawnAtLocation(MFRItems.PARACHUTE.get());
			discard();
		}
		return true;
	}

	@Override
	public void tick()
	{
		super.tick();
		for (Entity passenger : getPassengers())
			passenger.fallDistance = 0F;
		if (getHurtTime() > 0)
			entityData.set(HURT_TIME, getHurtTime() - 1);
		if (getDamage() > 0F)
			entityData.set(DAMAGE, getDamage() - 1F);
		if (level().isClientSide)
			return;

		Vec3 motion = getDeltaMovement();
		double before = motion.horizontalDistance();
		double y = motion.y;
		if (isInWater())
			y = (y < 0D ? y / 2D : y) + 0.007D;
		else
			y -= 0.04D;
		double x = motion.x;
		double z = motion.z;
		for (Entity passenger : getPassengers())
			if (passenger instanceof LivingEntity rider)
			{
				float angle = (rider.getYRot() - rider.xxa * 90F) * Mth.DEG_TO_RAD;
				x += -Mth.sin(angle) * speedMultiplier * rider.zza * 0.05D;
				z += Mth.cos(angle) * speedMultiplier * rider.zza * 0.05D;
			}
		double speed = Math.sqrt(x * x + z * z);
		if (speed > 0.35D)
		{
			x *= 0.35D / speed;
			z *= 0.35D / speed;
			speed = 0.35D;
		}
		if (speed > before && speedMultiplier < 0.35D)
			speedMultiplier = Math.min(0.35D, speedMultiplier + (0.35D - speedMultiplier) / 35D);
		else
			speedMultiplier = Math.max(0.07D, speedMultiplier - (speedMultiplier - 0.07D) / 35D);
		y *= 0.5D;
		if (onGround())
		{
			x *= 0.5D;
			z *= 0.5D;
		}
		move(MoverType.SELF, new Vec3(x, y, z));

		if (horizontalCollision && before > 0D || isTooHeavy())
		{
			for (int i = 0; i < 3; i++)
				spawnAtLocation(Items.WHITE_WOOL);
			for (int i = 0; i < 2; i++)
				spawnAtLocation(MFRItems.LEATHER_STRIP.get());
			discard();
			return;
		}
		if (onGround() || isInWater())
		{
			spawnAtLocation(MFRItems.PARACHUTE.get());
			discard();
			return;
		}
		setDeltaMovement(getDeltaMovement().multiply(0.99D, 0.95D, 0.99D));

		double dx = xo - getX();
		double dz = zo - getZ();
		if (dx * dx + dz * dz > 0.001D)
		{
			float target = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG);
			setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(target - getYRot()), -20F, 20F));
		}
	}

	private boolean isTooHeavy()
	{
		for (Entity passenger : getPassengers())
			if (passenger instanceof Player player && ArmourLoad.getWeight(player) > MAX_LOAD)
				return true;
		return false;
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag)
	{
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag)
	{
	}
}
