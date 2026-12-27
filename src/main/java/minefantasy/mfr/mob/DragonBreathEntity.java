/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.init.MFREntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A puff of dragon breath (1.12.2 EntityDragonBreath): flies like a fireball, grows as it goes and fades after a
 * second and a half, doing whatever its breed's breath does to what it touches.
 */
public class DragonBreathEntity extends AbstractHurtingProjectile {

	private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(DragonBreathEntity.class, EntityDataSerializers.INT);
	private static final float SIZE = 0.75F;
	private static final int LIFESPAN = 30;

	private float damage = 2F;

	public DragonBreathEntity(EntityType<? extends DragonBreathEntity> type, Level level)
	{
		super(type, level);
	}

	public DragonBreathEntity(Level level, LivingEntity shooter, double dx, double dy, double dz, float spread, DragonBreath breath, float damage)
	{
		super(MFREntities.DRAGON_BREATH.get(), level);
		setOwner(shooter);
		moveTo(shooter.getX(), shooter.getY(), shooter.getZ(), shooter.getYRot(), shooter.getXRot());
		dx += random.nextGaussian() * spread;
		dy += random.nextGaussian() * spread;
		dz += random.nextGaussian() * spread;
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length != 0D)
		{
			xPower = dx / length * 0.1D;
			yPower = dy / length * 0.1D;
			zPower = dz / length * 0.1D;
		}
		entityData.set(TYPE, breath.ordinal());
		this.damage = damage;
	}

	@Override
	protected void defineSynchedData()
	{
		super.defineSynchedData();
		entityData.define(TYPE, 0);
	}

	public DragonBreath getBreath()
	{
		return DragonBreath.byId(entityData.get(TYPE));
	}

	public net.minecraft.util.RandomSource getBreathRandom()
	{
		return random;
	}

	public float getDamage()
	{
		return damage;
	}

	@Override
	public void tick()
	{
		super.tick();
		if (tickCount >= LIFESPAN)
		{
			discard();
			return;
		}
		if (tickCount % 5 == 0)
			refreshDimensions();
		if (tickCount % 10 == 0 && !level().isClientSide)
		{
			BlockPos centre = blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, 1, 1)))
				getBreath().hitBlock(level(), pos.immutable(), this, false);
		}
	}

	/** Grows a quarter of its size every quarter second */
	@Override
	public EntityDimensions getDimensions(Pose pose)
	{
		float size = SIZE + SIZE / 4F * (tickCount / 5);
		return EntityDimensions.scalable(size, size);
	}

	@Override
	protected void onHitEntity(EntityHitResult result)
	{
		super.onHitEntity(result);
		if (!level().isClientSide && result.getEntity() != getOwner())
			getBreath().hitEntity(this, result.getEntity());
	}

	@Override
	protected void onHitBlock(BlockHitResult result)
	{
		super.onHitBlock(result);
		if (!level().isClientSide)
			getBreath().hitBlock(level(), result.getBlockPos().relative(result.getDirection()), this, true);
	}

	@Override
	protected void onHit(HitResult result)
	{
		super.onHit(result);
		if (!level().isClientSide)
			discard();
	}

	@Override
	protected boolean shouldBurn()
	{
		return false;
	}

	@Override
	protected ParticleOptions getTrailParticle()
	{
		return getBreath() == DragonBreath.FIRE ? ParticleTypes.SMOKE : ParticleTypes.CLOUD;
	}

	@Override
	public boolean isPickable()
	{
		return false;
	}

	@Override
	public boolean hurt(DamageSource source, float amount)
	{
		return false;
	}

	@Override
	protected boolean canHitEntity(Entity entity)
	{
		return super.canHitEntity(entity) && !(entity instanceof DragonBreathEntity);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag)
	{
		super.addAdditionalSaveData(tag);
		tag.putInt("type", entityData.get(TYPE));
		tag.putFloat("Damage", damage);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag)
	{
		super.readAdditionalSaveData(tag);
		entityData.set(TYPE, tag.getInt("type"));
		if (tag.contains("Damage"))
			damage = tag.getFloat("Damage");
	}
}
