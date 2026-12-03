/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * Dragons (1.12.2 EntityDragon). They come from the sky (see DragonSpawner), circle, swoop at their prey breathing
 * fire, frost, venom or ash, land to fight on foot and take off again; now and then they break off and circle away.
 * Older dragons are bigger, tougher and heal; an ancient one is a boss. They drop loot sacks and, past the young age,
 * maybe a dragon heart.
 */
public class DragonEntity extends Monster {

	private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> BREED = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> TERRESTRIAL = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> JAW = SynchedEntityData.defineId(DragonEntity.class, EntityDataSerializers.INT);

	private final ServerBossEvent bossEvent = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
	private int disengageTime;
	private boolean charging;
	/** Client: the wing beat, -40 to +74 degrees over a second */
	private int wingTick;

	public DragonEntity(EntityType<? extends DragonEntity> type, Level level)
	{
		super(type, level);
		moveControl = new DragonMoveControl();
		setNoGravity(true);
		xpReward = 50;
	}

	public static AttributeSupplier.Builder createAttributes()
	{
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60D).add(Attributes.ATTACK_DAMAGE, 4D)
				.add(Attributes.FOLLOW_RANGE, 256D).add(Attributes.MOVEMENT_SPEED, 0.3D);
	}

	@Override
	protected void registerGoals()
	{
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(4, new ChargeAttackGoal());
		goalSelector.addGoal(8, new MoveRandomGoal());
		goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 3F, 1F));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8F));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, DragonEntity.class).setAlertOthers());
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData()
	{
		super.defineSynchedData();
		entityData.define(TIER, 0);
		entityData.define(BREED, 0);
		entityData.define(TERRESTRIAL, false);
		entityData.define(JAW, 0);
	}

	// ------------------------------------------------------------------ breed and age

	public int getTier()
	{
		return entityData.get(TIER);
	}

	public DragonBreed getBreed()
	{
		int id = entityData.get(BREED);
		return id >= 0 && id < DragonBreed.values().length ? DragonBreed.values()[id] : DragonBreed.RED;
	}

	/** Sets the age (0 young to 4 ancient) and picks the breed of the land it's over (1.12.2 setDragon) */
	public void setDragon(int tier)
	{
		setDragon(tier, DragonBreed.forPlace(level(), blockPosition(), tier, random));
	}

	public void setDragon(int tier, DragonBreed breed)
	{
		tier = DragonBreed.clamp(tier);
		entityData.set(TIER, tier);
		entityData.set(BREED, breed.ordinal());
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(DragonBreed.getHealth(tier));
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DragonBreed.getBite(tier));
		setHealth(getMaxHealth());
		setMaxUpStep(1.25F + tier * 0.25F);
		xpReward = 50 * (tier + 1);
		bossEvent.setName(getDisplayName());
		refreshDimensions();
	}

	public float getScale()
	{
		return 0.6F + getTier() * 0.2F;
	}

	@Override
	public EntityDimensions getDimensions(Pose pose)
	{
		return super.getDimensions(pose).scale(getScale());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key)
	{
		super.onSyncedDataUpdated(key);
		if (TIER.equals(key))
			refreshDimensions();
	}

	/** "Young Red Dragon" (1.12.2 lang keys entity.dragon_young.name and entity.dragonbreed.red.name) */
	@Override
	protected Component getTypeName()
	{
		return Component.translatable("entity." + DragonBreed.TIER_NAMES[DragonBreed.clamp(getTier())] + ".name",
				Component.translatable("entity.dragonbreed." + getBreed().getName() + ".name"));
	}

	/** A random age for a dragon spawned on its own (1.12.2 getRandomTier): 25% young, 40% adult, 25% mature, 9% elder, 1% ancient */
	private int getRandomTier()
	{
		float f = random.nextFloat() * 100F;
		if (f < 25F)
			return 0;
		if (f < 50F)
			return 2;
		if (f < 59F)
			return 3;
		if (f < 60F)
			return 4;
		return 1;
	}

	@Nullable
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data,
			@Nullable CompoundTag tag)
	{
		setDragon(getRandomTier());
		return super.finalizeSpawn(level, difficulty, reason, data, tag);
	}

	@Override
	public int getMaxSpawnClusterSize()
	{
		return 1;
	}

	// ------------------------------------------------------------------ flight

	public boolean isTerrestrial()
	{
		return entityData.get(TERRESTRIAL);
	}

	public void setTerrestrial(boolean terrestrial)
	{
		entityData.set(TERRESTRIAL, terrestrial);
	}

	/** Breaks off the fight and flies to a random point up to 16 blocks away (1.12.2 disengage) */
	public void disengage(int time)
	{
		disengageTime = time;
		setTerrestrial(false);
		double x = getX() + (random.nextFloat() * 2F - 1F) * 16F;
		double y = getY() + random.nextFloat() * 16F;
		double z = getZ() + (random.nextFloat() * 2F - 1F) * 16F;
		moveControl.setWantedPosition(x, y, z, 0.8D);
		setTarget(null);
	}

	@Override
	public void tick()
	{
		if (level().isClientSide)
		{
			if (++wingTick >= 20)
			{
				wingTick = 0;
				if (!isTerrestrial())
					level().playLocalSound(getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 0.5F, 1.5F, false);
			}
		}
		else
		{
			int jaw = entityData.get(JAW);
			if (jaw > 0)
				entityData.set(JAW, jaw - 1);
			if (isInWater() && random.nextFloat() < 0.8F)
				getJumpControl().jump();
			if (disengageTime > 0)
				--disengageTime;
			else if (random.nextInt(getBreed().getDisengageChance(getTier())) == 0)
				disengage(100);
			if (onGround())
				setTerrestrial(true);
			if (random.nextInt(100) == 0 && getTarget() == null)
			{
				// idle take off
				setTerrestrial(false);
				jumpFromGround();
			}
			LivingEntity target = getTarget();
			if (target != null && target.getY() > getY() + 2D)
			{
				setTerrestrial(false);
				jumpFromGround();
			}
			float regen = DragonBreed.getRegen(getTier());
			if (regen > 0F && getHealth() < getMaxHealth() && tickCount % 100 == 0)
				heal(regen);
			bossEvent.setProgress(getHealth() / getMaxHealth());
		}
		super.tick();
		setNoGravity(true);
	}

	/** Client: degrees of the wing beat while hovering */
	public float getWingFlap()
	{
		return -40F + 6F * wingTick;
	}

	/** Client: how far the jaw is open, in degrees */
	public float getJawMove()
	{
		return entityData.get(JAW);
	}

	public void openJaw()
	{
		entityData.set(JAW, 20);
	}

	/** Client: the body tilts up to 45 degrees climbing or diving (1.12.2 getVertTailAngle) */
	public float getVertTailAngle()
	{
		Vec3 motion = getDeltaMovement();
		if ((motion.y > 0.05D || motion.y < -0.05D) && (motion.x != 0D || motion.z != 0D))
			return Mth.clamp((float) (45F * motion.y) * 5F, -45F, 45F);
		return 0F;
	}

	/** Landing hard on foot shakes the ground (1.12.2 fall and Shockwave "dragonstomp") */
	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source)
	{
		if (isTerrestrial() && !level().isClientSide)
			stomp(Math.min(distance / 2F, 3F) * getScale() / 2F);
		return false;
	}

	private void stomp(float power)
	{
		if (power <= 0F || !(level() instanceof ServerLevel server))
			return;
		double radius = power * 2D;
		server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2D, getZ(), 30, radius / 2D, 0.1D, radius / 2D, 0.05D);
		for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(radius + 1D)))
		{
			if (hit == this || hit instanceof DragonEntity)
				continue;
			double distance = hit.position().distanceTo(position()) / radius;
			if (distance > 1D)
				continue;
			double strength = 1D - distance;
			hit.hurt(MobDamage.source(level(), MobDamage.DRAGON_STOMP, this, this), (float) ((strength * strength + strength) / 2D * 8D * radius + 1D));
			Vec3 away = hit.position().subtract(position()).normalize().scale(strength);
			hit.push(away.x, Math.max(0.2D, away.y + 0.3D * strength), away.z);
		}
		if (MobConfig.DRAGON_GRIEF.get() && level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING))
		{
			int r = Mth.ceil(radius);
			for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-r, -1, -r), blockPosition().offset(r, 2, r)))
			{
				BlockState state = level().getBlockState(pos);
				if (state.is(net.minecraftforge.common.Tags.Blocks.GLASS) || state.is(net.minecraftforge.common.Tags.Blocks.GLASS_PANES))
				{
					level().playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1F, 0.75F + random.nextFloat() * 0.5F);
					level().destroyBlock(pos, false);
				}
			}
		}
	}

	// ------------------------------------------------------------------ fighting

	@Override
	public boolean doHurtTarget(Entity target)
	{
		boolean hit = super.doHurtTarget(target);
		if (hit)
			playSound(MFRSounds.DRAGON_BITE.get(), 1F, 0.9F + random.nextFloat() * 0.2F);
		return hit;
	}

	private void breathAt(LivingEntity target)
	{
		double dx = target.getX() - getX();
		double dy = target.getY() + target.getBbHeight() / 2D - (getY() + getBbHeight() / 2D);
		double dz = target.getZ() - getZ();
		DragonBreathEntity breath = new DragonBreathEntity(level(), this, dx, dy, dz, 1F, getBreed().getBreath(),
				DragonBreed.getBreathDamage(getTier()));
		Vec3 look = getViewVector(1F);
		breath.setPos(getX() + look.x, getY() + getBbHeight() / 2D + 0.5D, getZ() + look.z);
		level().addFreshEntity(breath);
	}

	// ------------------------------------------------------------------ drops

	@Override
	protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit)
	{
		super.dropCustomDeathLoot(source, looting, recentlyHit);
		int tier = getTier();
		int count = getLootCount(tier) + random.nextInt(looting + 1);
		for (int i = 0; i < count; i++)
			spawnAtLocation(tier == 4 ? MFRItems.LOOT_SACK_EXQUISITE.get() : MFRItems.LOOT_SACK_VALUABLE.get());
		if (tier == 4)
			spawnAtLocation(Items.NETHER_STAR);
		if (dropsHeart(tier))
			spawnAtLocation(MFRItems.DRAGON_HEART.get());
	}

	/** Young 1 valuable sack, adult 1, mature 2, elder 2-5, ancient 1 exquisite (1.12.2 getLootCount) */
	private int getLootCount(int tier)
	{
		return switch (tier)
		{
			case 3 -> 2 + random.nextInt(4);
			case 2 -> 2;
			default -> 1;
		};
	}

	/** Elder and ancient always, mature 75%, adult 15%, young never (1.12.2 didDropHeart) */
	private boolean dropsHeart(int tier)
	{
		float chance = MobConfig.DRAGON_HEART_CHANCE.get().floatValue();
		return switch (tier)
		{
			case 4, 3 -> true;
			case 2 -> random.nextFloat() * chance > 0.25F;
			case 1 -> random.nextFloat() * chance > 0.85F;
			default -> false;
		};
	}

	// ------------------------------------------------------------------ sounds

	@Override
	protected SoundEvent getAmbientSound()
	{
		return MFRSounds.DRAGON_SAY.get();
	}

	@Override
	public void playAmbientSound()
	{
		super.playAmbientSound();
		openJaw();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source)
	{
		return MFRSounds.DRAGON_HURT.get();
	}

	@Override
	protected void playHurtSound(DamageSource source)
	{
		super.playHurtSound(source);
		openJaw();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state)
	{
		playSound(MFRSounds.DRAGON_STEP.get(), 1F, 1F);
	}

	@Override
	protected float getSoundVolume()
	{
		return 2F;
	}

	// ------------------------------------------------------------------ boss bar and saving

	@Override
	public void startSeenByPlayer(ServerPlayer player)
	{
		super.startSeenByPlayer(player);
		bossEvent.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player)
	{
		super.stopSeenByPlayer(player);
		bossEvent.removePlayer(player);
	}

	@Override
	public void setCustomName(@Nullable Component name)
	{
		super.setCustomName(name);
		bossEvent.setName(getDisplayName());
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag)
	{
		super.addAdditionalSaveData(tag);
		tag.putString("Breed", getBreed().getName());
		tag.putInt("Tier", getTier());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag)
	{
		super.readAdditionalSaveData(tag);
		if (tag.contains("Breed"))
		{
			int tier = DragonBreed.clamp(tag.getInt("Tier"));
			entityData.set(TIER, tier);
			entityData.set(BREED, DragonBreed.byName(tag.getString("Breed")).ordinal());
			setMaxUpStep(1.25F + tier * 0.25F);
			xpReward = 50 * (tier + 1);
			bossEvent.setName(getDisplayName());
			refreshDimensions();
		}
	}

	// ------------------------------------------------------------------ AI

	/** Swoops at the target's eyes, biting when close and breathing within 16 blocks (1.12.2 AIChargeAttack) */
	class ChargeAttackGoal extends Goal {

		ChargeAttackGoal()
		{
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse()
		{
			LivingEntity target = getTarget();
			return target != null && !moveControl.hasWanted() && random.nextInt(7) == 0 && distanceToSqr(target) > 4D;
		}

		@Override
		public boolean canContinueToUse()
		{
			LivingEntity target = getTarget();
			return moveControl.hasWanted() && charging && target != null && target.isAlive();
		}

		@Override
		public void start()
		{
			LivingEntity target = getTarget();
			Vec3 eyes = target.getEyePosition(1F);
			moveControl.setWantedPosition(eyes.x, eyes.y, eyes.z, 1D);
			charging = true;
			playSound(MFRSounds.DRAGON_FIRE.get(), 1F, 1F);
			openJaw();
		}

		@Override
		public void stop()
		{
			charging = false;
		}

		@Override
		public boolean requiresUpdateEveryTick()
		{
			return true;
		}

		@Override
		public void tick()
		{
			LivingEntity target = getTarget();
			if (target == null)
				return;
			double distance = position().distanceTo(target.position());
			if (distance < 3D)
			{
				doHurtTarget(target);
				charging = false;
				return;
			}
			if (distance < 9D)
			{
				Vec3 eyes = target.getEyePosition(1F);
				moveControl.setWantedPosition(eyes.x, eyes.y, eyes.z, 1D);
			}
			if (distance < 16D)
				breathAt(target);
		}
	}

	/** Drifts to a random open spot nearby (1.12.2 AIMoveRandom) */
	class MoveRandomGoal extends Goal {

		MoveRandomGoal()
		{
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse()
		{
			return !moveControl.hasWanted() && random.nextInt(7) == 0;
		}

		@Override
		public boolean canContinueToUse()
		{
			return false;
		}

		@Override
		public void tick()
		{
			BlockPos origin = blockPosition();
			for (int i = 0; i < 3; ++i)
			{
				BlockPos pos = origin.offset(random.nextInt(15) - 7, random.nextInt(11) - 5, random.nextInt(15) - 7);
				if (level().isEmptyBlock(pos))
				{
					moveControl.setWantedPosition(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 0.25D);
					if (getTarget() == null)
						getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 180F, 20F);
					break;
				}
			}
		}
	}

	/** Flies straight at the wanted point, turning to face its target (1.12.2 AIMoveControl) */
	class DragonMoveControl extends MoveControl {

		DragonMoveControl()
		{
			super(DragonEntity.this);
		}

		@Override
		public void tick()
		{
			if (operation != Operation.MOVE_TO)
				return;
			Vec3 to = new Vec3(wantedX - getX(), wantedY - getY(), wantedZ - getZ());
			double distance = to.length();
			if (distance < getBoundingBox().getSize())
			{
				operation = Operation.WAIT;
				setDeltaMovement(getDeltaMovement().scale(0.5D));
				return;
			}
			setDeltaMovement(getDeltaMovement().add(to.scale(speedModifier * 0.05D / distance)));
			LivingEntity target = getTarget();
			Vec3 motion = getDeltaMovement();
			float yaw = target == null ? -((float) Mth.atan2(motion.x, motion.z)) * Mth.RAD_TO_DEG
					: -((float) Mth.atan2(target.getX() - getX(), target.getZ() - getZ())) * Mth.RAD_TO_DEG;
			setYRot(yaw);
			yBodyRot = yaw;
		}
	}
}
