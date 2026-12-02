/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A cogwork suit (1.12.2 EntityCogwork): a walking engine you climb into (right-click with refined fuel in it).
 * Without plating it's a bare frame that stops little; bolted plating (under a frame holder) stops most damage to
 * its wearer, keeps fire and drowning off and wears instead. It burns fuel by its weight, twice as fast when
 * running, gives its wearer endless stamina and a heavier punch, can jump, tramples soft ground, and lands from a
 * height with a shockwave.
 */
public class CogworkEntity extends LivingEntity {

	private static final EntityDataAccessor<String> PLATING = SynchedEntityData.defineId(CogworkEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(CogworkEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> BOLTS = SynchedEntityData.defineId(CogworkEntity.class, EntityDataSerializers.INT);

	/** kg of bare frame; plating adds its density x 30 units */
	private static final float FRAME_WEIGHT = 100F;
	/** 1.12.2 ArmourDesign.COGWORK: durability 4, rating 8 */
	private static final float DESIGN_DURABILITY = 4F;
	private static final float DESIGN_RATING = 8F;
	private static final float MAX_FUEL = 20F * 1200F;
	public static final int MAX_BOLTS = 16;

	/** Ticks the suit stands still: after climbing in, landing hard or being blasted */
	private int noMoveTime;
	private int jumpCooldown;
	private boolean wasOnGround = true;
	private double lastY;

	public CogworkEntity(EntityType<? extends CogworkEntity> type, Level level)
	{
		super(type, level);
		setMaxUpStep(1F);
		blocksBuilding = true;
	}

	public CogworkEntity(Level level)
	{
		this(MFREntities.COGWORK.get(), level);
	}

	public static AttributeSupplier.Builder createAttributes()
	{
		return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 40D).add(Attributes.MOVEMENT_SPEED, 0.25D)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1D);
	}

	@Override
	protected void defineSynchedData()
	{
		super.defineSynchedData();
		entityData.define(PLATING, "");
		entityData.define(FUEL, 0F);
		entityData.define(BOLTS, 0);
	}

	// ------------------------------------------------------------------ state

	public CustomMaterial getPlating()
	{
		return CustomMaterialRegistry.getMaterial(entityData.get(PLATING));
	}

	public void setPlating(String material)
	{
		entityData.set(PLATING, material);
		if (material.isEmpty())
			setHealth(getMaxHealth());
	}

	public boolean isFullyArmoured()
	{
		return getPlating() != CustomMaterialRegistry.NONE;
	}

	public float getFuel()
	{
		return entityData.get(FUEL);
	}

	public void setFuel(float fuel)
	{
		entityData.set(FUEL, Mth.clamp(fuel, 0F, MAX_FUEL));
	}

	public float getFuelFraction()
	{
		return getFuel() / MAX_FUEL;
	}

	public int getBolts()
	{
		return entityData.get(BOLTS);
	}

	public void setBolts(int bolts)
	{
		entityData.set(BOLTS, bolts);
	}

	public float getWeight()
	{
		CustomMaterial plating = getPlating();
		return FRAME_WEIGHT + (plating != CustomMaterialRegistry.NONE ? plating.getDensity() * CogworkArmourItem.UNITS : 0F);
	}

	/** Fuel per tick: a 200 kg suit burns one unit a tick */
	private float getFuelCost()
	{
		return getWeight() / 200F;
	}

	/** Armour class: plating hardness x 8, a bare frame 2 */
	public float getArmourClass()
	{
		CustomMaterial plating = getPlating();
		return plating != CustomMaterialRegistry.NONE
				? plating.getHardness() * DESIGN_RATING * MFRConfig.getF(MFRConfig.COGWORK_RATING) : 2F;
	}

	public boolean isPowered()
	{
		return noMoveTime == 0 && getFuel() > 0F && getControllingPassenger() != null;
	}

	/** Under a frame holder: plating can go on or come off (1.12.2 isUnderRepairFrame) */
	public boolean isUnderRepairFrame()
	{
		return FrameBlock.isStation(level(), BlockPos.containing(getX(), getY() + 3D, getZ()));
	}

	@Nullable
	@Override
	public LivingEntity getControllingPassenger()
	{
		return getFirstPassenger() instanceof Player player ? player : null;
	}

	// ------------------------------------------------------------------ ticking

	@Override
	public void tick()
	{
		super.tick();
		if (noMoveTime > 0)
			noMoveTime--;
		if (jumpCooldown > 0)
			jumpCooldown--;
		if (level().isClientSide)
		{
			spawnStepParticles();
			return;
		}
		if (isPowered())
			setFuel(getFuel() - getFuelCost() * (isSprinting() ? 3F : 1F));
		// Fuel for a jump (the rider's client moves the suit, so it's noticed here as a take-off)
		if (wasOnGround && !onGround() && getY() > lastY + 0.1D && getControllingPassenger() != null)
			setFuel(getFuel() - 5F * getFuelCost());
		wasOnGround = onGround();
		lastY = getY();

		LivingEntity rider = getControllingPassenger();
		if (rider == null)
			return;
		if (rider.isOnFire() && isFullyArmoured())
			rider.clearFire();
		if (isFullyArmoured())
			rider.setAirSupply(rider.getMaxAirSupply());
		int arrows = rider.getArrowCount();
		if (arrows > 0)
		{
			rider.setArrowCount(0);
			setArrowCount(getArrowCount() + arrows);
		}
		if (tickCount % 20 == 0 && !allowsApparel(rider, false))
			rider.stopRiding();
		if (tickCount % 100 == 0 && isPowered())
		{
			if (random.nextInt(20) == 0)
				playSound(MFRSounds.COGWORK_TOOT.get(), 0.5F, 1F);
			playSound(MFRSounds.COGWORK_IDLE.get(), 0.5F, 0.75F + random.nextFloat() * 0.5F);
		}
		if (getFuel() <= 0F && rider instanceof Player player && (player.zza != 0 || player.xxa != 0) && tickCount % 80 == 0)
			player.displayClientMessage(Component.translatable("vehicle.outOfFuel"), true);
		if (MFRConfig.get(MFRConfig.COGWORK_GRIEF) && random.nextInt(5) == 0)
			trample();
	}

	private void spawnStepParticles()
	{
		if (getControllingPassenger() == null || getDeltaMovement().horizontalDistanceSqr() < 2.5E-7D || random.nextInt(5) != 0)
			return;
		BlockState under = level().getBlockState(BlockPos.containing(getX(), getY() - 0.2D, getZ()));
		if (!under.isAir())
			level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, under), getX() + (random.nextFloat() - 0.5D) * getBbWidth(),
					getY() + 0.1D, getZ() + (random.nextFloat() - 0.5D) * getBbWidth(), 4D * (random.nextFloat() - 0.5D), 0.5D,
					(random.nextFloat() - 0.5D) * 4D);
	}

	/** Grass and farmland to dirt, glass smashed, ice to water; plants and snow layers flattened (1.12.2 damageBlock) */
	private void trample()
	{
		BlockPos ground = BlockPos.containing(getX(), getY() - 1D, getZ());
		BlockState state = level().getBlockState(ground);
		if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.FARMLAND))
			level().setBlockAndUpdate(ground, Blocks.DIRT.defaultBlockState());
		else if (state.is(net.minecraftforge.common.Tags.Blocks.GLASS))
			level().destroyBlock(ground, false);
		else if (state.is(Blocks.ICE))
		{
			level().setBlockAndUpdate(ground, Blocks.WATER.defaultBlockState());
			level().playSound(null, ground, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1F, 0.9F + random.nextFloat() * 0.2F);
		}
		BlockPos feet = ground.above();
		BlockState surface = level().getBlockState(feet);
		if (surface.is(Blocks.SNOW) || surface.canBeReplaced() && surface.getDestroySpeed(level(), feet) == 0F && !surface.getFluidState().isSource()
				&& !surface.isAir())
			level().destroyBlock(feet, false);
	}

	// ------------------------------------------------------------------ riding

	@Override
	protected void tickRidden(Player rider, Vec3 input)
	{
		super.tickRidden(rider, input);
		setYRot(rider.getYRot());
		yRotO = getYRot();
		setXRot(rider.getXRot() * 0.5F);
		setRot(getYRot(), getXRot());
		yBodyRot = yHeadRot = getYRot();
		if (level().isClientSide && isPowered() && onGround() && jumpCooldown == 0 && MFRConfig.get(MFRConfig.COGWORK_JUMP)
				&& minefantasy.mfr.client.cogwork.CogworkClient.isJumping(rider))
		{
			jumpCooldown = 10;
			Vec3 motion = getDeltaMovement();
			setDeltaMovement(motion.x, 0.42D, motion.z);
			if (isSprinting())
			{
				float angle = getYRot() * Mth.DEG_TO_RAD;
				setDeltaMovement(getDeltaMovement().add(-Mth.sin(angle) * 0.2D, 0D, Mth.cos(angle) * 0.2D));
			}
			hasImpulse = true;
			level().playLocalSound(getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 2F, 1F, false);
		}
	}

	/** Half the rider's input, a quarter backwards (1.12.2: controls / 2.5, then clamped and halved) */
	@Override
	protected Vec3 getRiddenInput(Player rider, Vec3 input)
	{
		if (!isPowered())
			return Vec3.ZERO;
		float strafe = Mth.clamp(rider.xxa / 2.5F, -1F, 1F) * 0.5F;
		float forward = Mth.clamp(rider.zza / 2.5F, -1F, 1F) * 0.5F;
		if (forward <= 0F)
			forward *= 0.5F;
		return new Vec3(strafe, 0D, forward);
	}

	@Override
	protected float getRiddenSpeed(Player rider)
	{
		return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (isSprinting() ? 2F : 1F);
	}

	@Override
	public boolean isSprinting()
	{
		LivingEntity rider = getControllingPassenger();
		return isPowered() && rider != null && rider.isSprinting() && rider.zza > 0;
	}

	@Override
	public double getPassengersRidingOffset()
	{
		return 0.5D;
	}

	@Override
	public boolean shouldRiderSit()
	{
		return false;
	}

	/** The suit itself never catches fire (1.12.2 setFire) */
	@Override
	public void setSecondsOnFire(int seconds)
	{
	}

	@Override
	public boolean isPickable()
	{
		return getControllingPassenger() == null && super.isPickable();
	}

	@Override
	public boolean isPushable()
	{
		return false;
	}

	@Override
	public void knockback(double strength, double x, double z)
	{
	}

	/**
	 * Whether the rider's worn armour fits inside (common config cogwork apparel: -1 none, 0 light, 1 medium, 2 any;
	 * 1.12.2 allowEquipment)
	 */
	public static boolean allowsApparel(LivingEntity user, boolean tell)
	{
		int allowed = MFRConfig.get(MFRConfig.COGWORK_APPAREL);
		if (allowed >= 2)
			return true;
		boolean fits;
		String message;
		if (allowed >= 0)
		{
			fits = ArmourCalculator.getBulk(user) <= allowed;
			message = "vehicle.tooBigArmour";
		}
		else
		{
			fits = true;
			for (ItemStack worn : user.getArmorSlots())
				if (!worn.isEmpty())
					fits = false;
			message = "vehicle.noArmour";
		}
		if (!fits && tell && user instanceof Player player)
			player.displayClientMessage(Component.translatable(message), true);
		return fits;
	}

	// ------------------------------------------------------------------ interaction

	@Override
	public InteractionResult interact(Player player, InteractionHand hand)
	{
		ItemStack held = player.getItemInHand(hand);
		if (level().isClientSide)
			return InteractionResult.SUCCESS;
		SmithingData.ForgeFuel fuel = SmithingData.getFuel(held);
		if (fuel != null && fuel.refined())
		{
			if (getFuel() < MAX_FUEL)
			{
				setFuel(getFuel() + fuel.duration() * MFRConfig.getF(MFRConfig.COGWORK_FUEL));
				if (!player.getAbilities().instabuild)
				{
					ItemStack container = held.getCraftingRemainingItem();
					held.shrink(1);
					minefantasy.mfr.util.ItemUtil.giveOrDrop(player, container);
				}
				playSound(SoundEvents.FIRECHARGE_USE, 0.5F, 1.5F);
			}
			return InteractionResult.CONSUME;
		}
		if (getControllingPassenger() != null)
			return InteractionResult.PASS;
		if (isUnderRepairFrame())
		{
			if (!isFullyArmoured() && held.getItem() instanceof CogworkArmourItem)
				return fitPlating(player, hand, held);
			if (isFullyArmoured() && ToolHelper.getToolType(held) == Tool.SPANNER)
				return removePlating(player, hand);
		}
		if (player.getVehicle() != null)
			return InteractionResult.PASS;
		if (getFuel() <= 0F)
		{
			player.displayClientMessage(Component.translatable("vehicle.noFuel"), true);
			return InteractionResult.CONSUME;
		}
		if (allowsApparel(player, true))
		{
			noMoveTime = 20;
			player.startRiding(this);
			playSound(SoundEvents.PISTON_CONTRACT, 1F, 0.6F);
		}
		return InteractionResult.CONSUME;
	}

	/** Sixteen bolts, one a click, then the plating goes on, worn as it was (1.12.2 processInitialInteract) */
	private InteractionResult fitPlating(Player player, InteractionHand hand, ItemStack plating)
	{
		CustomMaterial material = MaterialHelper.getMain(plating);
		if (material == CustomMaterialRegistry.NONE)
			return InteractionResult.PASS;
		player.swing(hand, true);
		if (getBolts() < MAX_BOLTS)
		{
			ItemStack bolts = findBolts(player);
			if (bolts.isEmpty() && !player.getAbilities().instabuild)
			{
				player.displayClientMessage(Component.translatable("vehicle.noBolts"), true);
				return InteractionResult.CONSUME;
			}
			if (!player.getAbilities().instabuild)
				bolts.shrink(1);
			playSound(SoundEvents.HORSE_ARMOR, 1F, 1F);
			setBolts(getBolts() + 1);
			return InteractionResult.CONSUME;
		}
		setPlating(material.getName());
		setHealth(getMaxHealth() * CogworkArmourItem.getCondition(plating));
		if (!player.getAbilities().instabuild)
			plating.shrink(1);
		return InteractionResult.CONSUME;
	}

	/** A spanner takes plating and bolts back off (1.12.2 processInitialInteract) */
	private InteractionResult removePlating(Player player, InteractionHand hand)
	{
		player.swing(hand, true);
		playSound(SoundEvents.HORSE_ARMOR, 1.2F, 1F);
		if (getBolts() > 0 && !player.getAbilities().instabuild)
			give(player, new ItemStack(MFRItems.BOLT.get(), getBolts()));
		setBolts(0);
		if (!player.getAbilities().instabuild)
			give(player, ((CogworkArmourItem) MFRItems.COGWORK_ARMOUR.get()).create(getPlating().getName(), 1F - getHealth() / getMaxHealth()));
		playSound(SoundEvents.IRON_GOLEM_ATTACK, 1F, 1F);
		setPlating("");
		return InteractionResult.CONSUME;
	}

	private void give(Player player, ItemStack stack)
	{
		if (!player.getInventory().add(stack))
			spawnAtLocation(stack, 0F);
	}

	private static ItemStack findBolts(Player player)
	{
		for (InteractionHand hand : InteractionHand.values())
			if (player.getItemInHand(hand).is(MFRItems.BOLT.get()))
				return player.getItemInHand(hand);
		for (int i = 0; i < player.getInventory().getContainerSize(); i++)
			if (player.getInventory().getItem(i).is(MFRItems.BOLT.get()))
				return player.getInventory().getItem(i);
		return ItemStack.EMPTY;
	}

	// ------------------------------------------------------------------ damage

	/** Blows aimed at a worn suit land on its wearer, where the suit takes them (see CogworkEvents) */
	@Override
	public boolean hurt(DamageSource source, float amount)
	{
		LivingEntity rider = getControllingPassenger();
		if (rider != null && !source.is(DamageTypes.FELL_OUT_OF_WORLD))
			return rider.hurt(source, amount);
		if (source.is(DamageTypeTags.IS_EXPLOSION))
		{
			noMoveTime = 20;
			amount *= 1.5F;
		}
		if (source.is(DamageTypeTags.IS_FIRE))
			amount *= Mth.clamp(1F - getFireResist(), 0F, 1F);
		return super.hurt(source, amount);
	}

	private float getFireResist()
	{
		CustomMaterial plating = getPlating();
		return plating != CustomMaterialRegistry.NONE ? plating.getFireResistance() / 100F : 0F;
	}

	/**
	 * What reaches the wearer of a blow: the suit takes the blow itself, and its armour class divides what gets
	 * through. Fire and magic don't reach a fully plated wearer at all (1.12.2 modifyDamage).
	 */
	public float absorb(LivingEntity wearer, DamageSource source, float amount)
	{
		if (source.is(DamageTypes.WITHER) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC))
			return isFullyArmoured() ? 0F : amount;
		if (source.is(DamageTypes.STARVE) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FELL_OUT_OF_WORLD))
			return amount;
		if (source.is(DamageTypeTags.IS_EXPLOSION))
			noMoveTime = 20;
		wear(source, amount);
		if (source.is(DamageTypeTags.IS_FIRE) && isFullyArmoured())
			return 0F;
		if (source.is(DamageTypeTags.BYPASSES_ARMOR) && !isFullyArmoured())
			return amount;
		return amount / getArmourClass();
	}

	/**
	 * Damage to the suit itself (1.12.2 damageEntity): a bare frame only comes apart to a spanner, fire or the void
	 * when no one's inside; plating soaks it up by its durability and is wrecked when it runs out.
	 */
	@Override
	protected void actuallyHurt(DamageSource source, float amount)
	{
		if (!isInvulnerableTo(source))
			wear(source, amount);
	}

	private void wear(DamageSource source, float amount)
	{
		CustomMaterial plating = getPlating();
		if (plating == CustomMaterialRegistry.NONE)
		{
			boolean spanner = source.getEntity() instanceof LivingEntity attacker
					&& ToolHelper.getToolType(attacker.getMainHandItem()) == Tool.SPANNER;
			boolean destroy = spanner || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
			setHealth(destroy && getControllingPassenger() == null ? 0F : getMaxHealth());
			return;
		}
		if (amount <= 0F)
			return;
		float hp = plating.getDurability() * DESIGN_DURABILITY * 20F * MFRConfig.getF(MFRConfig.COGWORK_DURABILITY);
		float health = getHealth() - amount * getMaxHealth() / Math.max(1F, hp);
		if (health <= 1F)
		{
			setPlating("");
			health = getMaxHealth();
			playSound(SoundEvents.ITEM_BREAK, 1F, 0.5F);
		}
		setHealth(health);
		if (!source.is(DamageTypeTags.IS_FIRE))
			playSound(SoundEvents.IRON_GOLEM_ATTACK, 1F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1F);
	}

	@Override
	public void heal(float amount)
	{
	}

	@Override
	public boolean canBeAffected(MobEffectInstance effect)
	{
		return false;
	}

	@Override
	public boolean canBreatheUnderwater()
	{
		return true;
	}

	/** A hard landing shakes the ground instead of hurting (1.12.2 fall, initImpactLanding) */
	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source)
	{
		if (distance > 2F && !level().isClientSide)
		{
			noMoveTime = 10;
			shockwave(Math.min(distance / 2F, 3F) / 2F);
		}
		return false;
	}

	/**
	 * Knocks back and hurts everything near the landing but the suit and its wearer (1.12.2 Shockwave, whose
	 * entity check only ever passed boats and minecarts, so it hit almost nothing)
	 */
	private void shockwave(float power)
	{
		double radius = power * 2D;
		LivingEntity rider = getControllingPassenger();
		Entity cause = rider != null ? rider : this;
		level().playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 0.5F, 0.6F);
		if (level() instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2D, getZ(), 30, radius / 2D, 0.1D, radius / 2D, 0.05D);
		for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(radius + 1D)))
		{
			if (target == this || target == rider)
				continue;
			double distance = target.position().distanceTo(position()) / radius;
			if (distance > 1D)
				continue;
			double strength = 1D - distance;
			float damage = (int) ((strength * strength + strength) / 2D * 8D * radius + 1D);
			target.hurt(damageSources().mobAttack(cause instanceof LivingEntity living ? living : this), Math.min(64F, 4F + damage / 2F));
			Vec3 away = target.position().subtract(position()).normalize().scale(strength);
			target.push(away.x, Math.max(0.2D, away.y + 0.3D * strength), away.z);
		}
	}

	/** Walking into things while powered shoves and bruises them (1.12.2 collideWithEntity) */
	@Override
	protected void doPush(Entity other)
	{
		super.doPush(other);
		LivingEntity rider = getControllingPassenger();
		if (level().isClientSide || !isPowered() || other == rider || rider == null || !(other instanceof LivingEntity))
			return;
		double mine = getBbWidth() * getBbWidth() * getBbHeight();
		double theirs = Math.max(0.01D, other.getBbWidth() * other.getBbWidth() * other.getBbHeight());
		float force = (float) (Math.hypot(rider.zza / 2.5F, rider.xxa / 2.5F) * mine / theirs);
		if (force <= 0F)
			return;
		playSound(SoundEvents.IRON_GOLEM_HURT, 1F, 1F);
		Vec3 away = other.position().subtract(position()).normalize().scale(force * 0.25D);
		other.push(away.x, force / 16D, away.z);
		other.hurt(damageSources().mobAttack(rider), force);
	}

	@Override
	protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit)
	{
		spawnAtLocation(MFRBlocks.BLOCK_COGWORK_HELM.get());
		spawnAtLocation(MFRBlocks.BLOCK_COGWORK_CHESTPLATE.get());
		spawnAtLocation(MFRBlocks.BLOCK_COGWORK_LEGS.get());
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source)
	{
		return SoundEvents.IRON_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound()
	{
		return SoundEvents.IRON_GOLEM_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state)
	{
		playSound(SoundEvents.PISTON_EXTEND, 0.25F, 1F);
		playSound(SoundEvents.IRON_GOLEM_STEP, 1F, 1F);
	}

	// ------------------------------------------------------------------ equipment (none)

	@Override
	public Iterable<ItemStack> getArmorSlots()
	{
		return NonNullList.withSize(4, ItemStack.EMPTY);
	}

	@Override
	public ItemStack getItemBySlot(EquipmentSlot slot)
	{
		return ItemStack.EMPTY;
	}

	@Override
	public void setItemSlot(EquipmentSlot slot, ItemStack stack)
	{
	}

	@Override
	public HumanoidArm getMainArm()
	{
		return HumanoidArm.RIGHT;
	}

	// ------------------------------------------------------------------ saving

	@Override
	public void addAdditionalSaveData(CompoundTag tag)
	{
		super.addAdditionalSaveData(tag);
		tag.putString("plating", entityData.get(PLATING));
		tag.putFloat("fuel", getFuel());
		tag.putInt("bolts", getBolts());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag)
	{
		super.readAdditionalSaveData(tag);
		entityData.set(PLATING, tag.getString("plating"));
		setFuel(tag.getFloat("fuel"));
		setBolts(tag.getInt("bolts"));
	}
}
