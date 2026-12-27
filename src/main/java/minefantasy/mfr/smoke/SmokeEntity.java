/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.smoke;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A drifting smoke cloud (1.12.2 EntitySmoke). It rises slowly, vanishes when it bumps into a block or after 30
 * seconds, and gives anything living it touches hunger, sometimes nausea, then blindness, then wither.
 * The undead don't mind.
 */
public class SmokeEntity extends Entity {

	private static final int LIFETIME = 600;

	public SmokeEntity(EntityType<? extends SmokeEntity> type, Level level)
	{
		super(type, level);
		noPhysics = false;
	}

	@Override
	protected void defineSynchedData()
	{
	}

	@Override
	public void tick()
	{
		super.tick();
		if (tickCount >= LIFETIME)
		{
			discard();
			return;
		}
		Vec3 motion = getDeltaMovement().add(0, 0.01, 0).scale(isInWater() ? 0.8 : 0.95);
		setDeltaMovement(motion);
		move(MoverType.SELF, motion);
		if (level().isClientSide)
		{
			level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.5, getZ(), 0, 0, 0);
			return;
		}
		if (horizontalCollision || verticalCollision)
		{
			discard();
			return;
		}
		for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.0)))
			poison(living);
	}

	private void poison(LivingEntity living)
	{
		if (living.getMobType() == MobType.UNDEAD)
			return;
		living.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20, 0));
		if (random.nextInt(20) != 0)
			return;
		if (living.hasEffect(MobEffects.BLINDNESS))
			living.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0));
		else if (living.hasEffect(MobEffects.CONFUSION))
			living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
		else
			living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag)
	{
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag)
	{
	}

	/** Clouds aren't worth saving */
	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket()
	{
		return new ClientboundAddEntityPacket(this);
	}

	@Override
	public boolean shouldBeSaved()
	{
		return false;
	}

	@Override
	public boolean isPickable()
	{
		return false;
	}
}
