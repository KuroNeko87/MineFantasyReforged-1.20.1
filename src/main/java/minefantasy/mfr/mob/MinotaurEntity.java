/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.block.BerryBushBlock;
import minefantasy.mfr.bomb.BombEntity;
import minefantasy.mfr.bomb.Explosive;
import minefantasy.mfr.cogwork.PowerArmour;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.weapon.CombatEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Minotaurs (1.12.2 EntityMinotaur). They pound with their fists or weapons, gore with their horns, grab smaller
 * foes and hurl them, leap onto blockers to smash through their guard, and go beserk when badly hurt, shrugging off
 * blows and tearing their prey apart. Rage builds as they're hit and fades over time; the ranked ones are smarter,
 * better armoured and armed, and the warlords throw bombs. Frost minotaurs fear fire; dread ones don't burn.
 */
public class MinotaurEntity extends Monster {

	public static final byte ATTACK_BASIC = 0;
	public static final byte ATTACK_GORE = 1;
	public static final byte ATTACK_BESERK = 2;
	public static final byte ATTACK_POWER = 3;

	private static final EntityDataAccessor<Byte> ATTACK = SynchedEntityData.defineId(MinotaurEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> SPECIES = SynchedEntityData.defineId(MinotaurEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(MinotaurEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> RAGE = SynchedEntityData.defineId(MinotaurEntity.class, EntityDataSerializers.INT);

	private int grabCooldown;
	private int specialAttackTime;
	private boolean canBreakDoors;
	private final BreakDoorGoal breakDoor = new BreakDoorGoal(this, difficulty -> difficulty == Difficulty.HARD);

	public MinotaurEntity(EntityType<? extends MinotaurEntity> type, Level level)
	{
		super(type, level);
		setMaxUpStep(1F);
		xpReward = 10;
	}

	public static AttributeSupplier.Builder createAttributes()
	{
		return Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 24D).add(Attributes.MOVEMENT_SPEED, 0.35D)
				.add(Attributes.ATTACK_DAMAGE, 5D).add(Attributes.MAX_HEALTH, 30D);
	}

	@Override
	protected void registerGoals()
	{
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1D, false));
		goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1D));
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.5D));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12F));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
		// lesser minotaurs go for anything that moves (1.12.2 AIAttackNearest)
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
				target -> getTier() == 0 && !(target instanceof MinotaurEntity)));
	}

	@Override
	protected void defineSynchedData()
	{
		super.defineSynchedData();
		entityData.define(ATTACK, ATTACK_BASIC);
		entityData.define(SPECIES, 0);
		entityData.define(TIER, 0);
		entityData.define(RAGE, 0);
	}

	// ------------------------------------------------------------------ kind and rank

	public int getSpecies()
	{
		return entityData.get(SPECIES);
	}

	public int getTier()
	{
		return entityData.get(TIER);
	}

	/** Kind and rank: health, xp and how far it chases (1.12.2 setMob, which forgot the health) */
	public void setMob(int species, int tier)
	{
		species = MinotaurBreed.clampSpecies(species);
		tier = MinotaurBreed.clampTier(tier);
		entityData.set(SPECIES, species);
		entityData.set(TIER, tier);
		xpReward = MinotaurBreed.getXp(species, tier);
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(MinotaurBreed.getHealth(tier));
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(MinotaurBreed.getPound(tier));
		if (tier >= 3)
			getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(16D);
		setHealth(getMaxHealth());
	}

	/** A minotaur placed by a structure: its rank, its weapon, and the ground it guards (1.12.2 worldGenTier) */
	public void worldGenTier(int species, int tier)
	{
		setMob(species, tier);
		setLoadout();
		if (tier > 0)
			restrictTo(blockPosition(), tier > 1 ? 12 : 24);
	}

	/** Ranked minotaurs carry a forged greatsword, katana, battleaxe, warhammer, spear or halberd; warlords an ornate greatsword */
	public void setLoadout()
	{
		String metal = MinotaurBreed.getWeaponMetal(getTier());
		if (metal == null)
			return;
		Item weapon;
		if (getTier() == 3)
			weapon = MFRItems.ORNATE_GREATSWORD.get();
		else
		{
			Item[] list = {MFRItems.STANDARD_GREATSWORD.get(), MFRItems.STANDARD_KATANA.get(), MFRItems.STANDARD_BATTLEAXE.get(),
					MFRItems.STANDARD_WARHAMMER.get(), MFRItems.STANDARD_SPEAR.get(), MFRItems.STANDARD_HALBEARD.get()};
			weapon = list[random.nextInt(list.length)];
		}
		setItemSlot(EquipmentSlot.MAINHAND, MaterialHelper.construct(weapon, metal, "oak_wood"));
		setDropChance(EquipmentSlot.MAINHAND, 1F);
	}

	@Nullable
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data,
			@Nullable CompoundTag tag)
	{
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
		setMob(MinotaurBreed.getSpecies(level.getLevel(), blockPosition()), 0);
		setLoadout();
		setCanBreakDoors(random.nextFloat() < difficulty.getSpecialMultiplier() * 0.1F);
		return result;
	}

	private void setCanBreakDoors(boolean enabled)
	{
		if (canBreakDoors == enabled)
			return;
		canBreakDoors = enabled;
		if (getNavigation() instanceof GroundPathNavigation navigation)
			navigation.setCanOpenDoors(enabled);
		if (enabled)
			goalSelector.addGoal(1, breakDoor);
		else
			goalSelector.removeGoal(breakDoor);
	}

	@Override
	protected Component getTypeName()
	{
		return Component.translatable(MinotaurBreed.getName(getSpecies(), getTier()));
	}

	@Override
	public boolean fireImmune()
	{
		return getSpecies() == MinotaurBreed.NETHER || super.fireImmune();
	}

	@Override
	public boolean removeWhenFarAway(double distance)
	{
		return !MinotaurBreed.isSpecial(getTier());
	}

	// ------------------------------------------------------------------ rage and attacks

	public byte getAttack()
	{
		return entityData.get(ATTACK);
	}

	private void setAttack(byte attack)
	{
		entityData.set(ATTACK, attack);
	}

	public int getRageVariable()
	{
		return entityData.get(RAGE);
	}

	private void setRage(int rage)
	{
		entityData.set(RAGE, Math.max(0, rage));
	}

	private void addRage(int rage)
	{
		setRage(getRageVariable() + rage);
	}

	/** Bloodied minotaurs are always at full rage */
	public int getRageLevel()
	{
		return isBloodied() ? 100 : getRageVariable();
	}

	public boolean isBloodied()
	{
		return getHealth() < getMaxHealth() * MinotaurBreed.getBeserkThreshold(getTier()) / 100F;
	}

	/** Head lowered for a gore, in degrees */
	public float getHeadChargeAngle()
	{
		return getAttack() == ATTACK_GORE ? 80F : 0F;
	}

	private int getIntelligence()
	{
		return MinotaurBreed.getIntelligence(getTier());
	}

	@Override
	public void tick()
	{
		super.tick();
		if (level().isClientSide)
			return;
		if (getRageLevel() == 0 && getTarget() == null && tickCount % 40 == 0)
			forage();
		if (tickCount % 20 == 0 && !isBloodied() && getRageVariable() > 0)
			setRage(Math.min(50, getRageVariable() - 1));
		if (grabCooldown > 0)
			--grabCooldown;
		if (specialAttackTime > 0)
			--specialAttackTime;
		byte attack = getAttack();
		if ((attack == ATTACK_GORE || attack == ATTACK_POWER) && specialAttackTime == 0)
			initBasicAttack();
		LivingEntity target = getTarget();
		if (target != null)
		{
			if (getRageLevel() > 20 && getAttack() != ATTACK_BESERK && getMainHandItem().isEmpty() && random.nextInt(100) == 0)
				initHeadbutt();
			boolean blocking = target instanceof Player player && isBlocking(player);
			int smarts = getIntelligence();
			boolean leap = smarts > 0 ? random.nextInt(10) < smarts : getRageLevel() > 40 && random.nextInt(50) == 0;
			if (leap && getAttack() != ATTACK_BESERK && onGround() && blocking && distanceTo(target) < 4F)
			{
				jumpFromGround();
				initPowerAttack();
			}
			double distance = distanceToSqr(target);
			if (MinotaurBreed.throwsBombs(getTier()) && !isBehind(target) && distance > 6D && distance < 60D && random.nextInt(50) == 0
					&& getAttack() == ATTACK_BASIC)
				throwBomb();
			if (tickCount % 20 == 0 && (getRageLevel() <= 0 || !hasLineOfSight(target)) && random.nextInt(50 + 50 * smarts) == 0)
				setTarget(null);
		}
		boolean beserk = getRageLevel() >= 100 && isBloodied();
		if (getAttack() == ATTACK_BESERK)
		{
			if (!beserk)
				initBasicAttack();
			else
				swing(InteractionHand.MAIN_HAND);
		}
		else if (beserk)
			initBeserk();
	}

	private static boolean isBlocking(Player player)
	{
		return player.isBlocking() || (player.isUsingItem() && player.getUseItem().getUseAnimation() == UseAnim.BLOCK);
	}

	/** Behind the target's shoulders, a quarter turn either side of straight behind (1.12.2 TacticalManager.isFlankedBy, 270 degrees) */
	private boolean isBehind(LivingEntity target)
	{
		double angle = Math.toDegrees(Math.atan2(getZ() - target.getZ(), getX() - target.getX())) - 90D;
		double diff = Mth.wrapDegrees(angle - target.getYHeadRot());
		return Math.abs(diff) > 135D;
	}

	/** Heads to ripe berries and crops nearby and eats them, healing (1.12.2 forage, which never found anything) */
	private void forage()
	{
		if (random.nextInt(100) == 0)
		{
			for (BlockPos pos : BlockPos.randomInCube(random, 20, blockPosition(), 8))
				if (isFood(level().getBlockState(pos)))
				{
					getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.6D);
					return;
				}
			return;
		}
		BlockPos pos = blockPosition();
		BlockState state = level().getBlockState(pos);
		if (!isFood(state))
			return;
		playSound(SoundEvents.GENERIC_EAT, 1F, 0.75F);
		swing(InteractionHand.MAIN_HAND);
		if (state.getBlock() instanceof BerryBushBlock)
		{
			heal(10F);
			level().setBlock(pos, state.setValue(BerryBushBlock.AGE, 0), 2);
		}
		else
		{
			heal(5F);
			level().playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1F, 1F);
			level().destroyBlock(pos, false);
		}
	}

	private boolean isFood(BlockState state)
	{
		if (state.getBlock() instanceof BerryBushBlock)
			return state.getValue(BerryBushBlock.AGE) >= BerryBushBlock.MAX_AGE;
		return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)
				&& level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
	}

	private void initBeserk()
	{
		// throws its weapon aside and fights with its hands (1.12.2 TacticalManager.tryDisarm)
		ItemStack weapon = getMainHandItem();
		if (!weapon.isEmpty())
		{
			spawnAtLocation(weapon.copy());
			setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		}
		setSprinting(true);
		setAttack(ATTACK_BESERK);
	}

	private void initPowerAttack()
	{
		setSprinting(true);
		specialAttackTime = 30;
		setAttack(ATTACK_POWER);
	}

	private void initHeadbutt()
	{
		setSprinting(true);
		specialAttackTime = 20;
		setAttack(ATTACK_GORE);
	}

	private void initBasicAttack()
	{
		setSprinting(false);
		specialAttackTime = 0;
		setAttack(ATTACK_BASIC);
	}

	/** A shrapnel bomb in a ceramic casing (1.12.2 throwBomb) */
	private void throwBomb()
	{
		ItemStack bomb = new Explosive(Explosive.Casing.CERAMIC, Explosive.Filling.SHRAPNEL, Explosive.Fuse.BASIC,
				Explosive.Powder.BLACK, false).write(new ItemStack(MFRItems.BOMB_CUSTOM.get()));
		level().addFreshEntity(new BombEntity(level(), this, bomb));
		swing(InteractionHand.MAIN_HAND);
	}

	@Override
	public boolean hurt(DamageSource source, float damage)
	{
		if (source.is(DamageTypeTags.IS_FIRE) && getSpecies() == MinotaurBreed.FROST)
			damage *= 2F;
		if (!super.hurt(source, damage))
			return false;
		if (source.getDirectEntity() != null && !level().isClientSide)
			addRage(getIntelligence() >= 1 ? (int) (damage / 2F) : (int) damage);
		return true;
	}

	/**
	 * Its hide and armour soak blows: the rating against this kind of blow (blunt hurts it most, cuts least), more
	 * while beserk (1.12.2 getArmourRating and damageEntity)
	 */
	@Override
	protected void actuallyHurt(DamageSource source, float damage)
	{
		float dt = getAttack() == ATTACK_BESERK ? 5F : 2F;
		float rating = MinotaurBreed.getArmourRating(getSpecies(), getTier()) / 100F
				* minefantasy.mfr.armour.ArmourCalculator.adjustForSource(source, dt, new float[] {0.75F, 1F, 0.5F});
		super.actuallyHurt(source, damage / (1F + Math.max(0F, rating)));
	}

	private ResourceKey<DamageType> getAttackType()
	{
		return switch (getAttack())
		{
			case ATTACK_GORE -> MobDamage.MINOTAUR_GORE;
			case ATTACK_BESERK -> MobDamage.MINOTAUR_BESERK;
			default -> MobDamage.MINOTAUR_POUND;
		};
	}

	private float getHitDamage()
	{
		byte attack = getAttack();
		int tier = getTier();
		if (attack != ATTACK_GORE && !getMainHandItem().isEmpty())
		{
			// armed: a little less, the weapon's traits doing the rest (1.12.2)
			float melee = attack == ATTACK_BESERK ? MinotaurBreed.getBeserk(tier) : MinotaurBreed.getPound(tier);
			return Math.max(2F, melee - 2F);
		}
		if (attack == ATTACK_GORE)
			return MinotaurBreed.getGore(tier);
		if (attack == ATTACK_BESERK)
			return MinotaurBreed.getBeserk(tier);
		return MinotaurBreed.getPound(tier);
	}

	/** Pound, gore or maul; grab, hurl, disarm (1.12.2 attackEntityAsMob) */
	@Override
	public boolean doHurtTarget(Entity target)
	{
		if (level().getDifficulty() == Difficulty.PEACEFUL && target instanceof Player)
			return false;
		if (!hasLineOfSight(target))
			return false;
		if (getAttack() == ATTACK_POWER && getDeltaMovement().y > 0D && target.getY() < getY())
			return false;
		float damage = getHitDamage();
		if (getRageLevel() > 50)
			addRage((int) (damage * 1.5F));
		int tier = getTier();
		if (getPassengers().isEmpty())
		{
			if (grabCooldown <= 0 && random.nextInt(100) < MinotaurBreed.getGrabChance(tier, getAttack() == ATTACK_BESERK) && canPickUp(target))
				target.startRiding(this, true);
		}
		else if (getPassengers().contains(target) && random.nextInt(100) < MinotaurBreed.getThrowChance(tier))
		{
			ejectPassengers();
			grabCooldown = 60;
			CombatEvents.knockback(target, this, 4F, 1F);
		}
		if (getAttack() == ATTACK_POWER && fallDistance > 0F && target instanceof Player player && isBlocking(player)
				&& random.nextInt(100) < MinotaurBreed.getDisarmChance(tier))
			disarm(player);
		if (target instanceof LivingEntity living)
			damage += net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(getMainHandItem(), living.getMobType());
		boolean hit = target.hurt(MobDamage.source(level(), getAttackType(), this, this), damage);
		if (hit)
		{
			swing(InteractionHand.MAIN_HAND);
			int knockback = getAttack() == ATTACK_GORE ? (getSpecies() == MinotaurBreed.NETHER ? 4 : 2) : 0;
			knockback += net.minecraft.world.item.enchantment.EnchantmentHelper.getKnockbackBonus(this);
			if (knockback > 0)
			{
				float yaw = getYRot() * Mth.DEG_TO_RAD;
				target.push(-Mth.sin(yaw) * knockback * 0.5F, 0.1D, Mth.cos(yaw) * knockback * 0.5F);
				setDeltaMovement(getDeltaMovement().multiply(0.6D, 1D, 0.6D));
			}
			int fire = net.minecraft.world.item.enchantment.EnchantmentHelper.getFireAspect(this);
			if (fire > 0)
				target.setSecondsOnFire(fire * 4);
			doEnchantDamageEffects(this, target);
			setLastHurtMob(target);
		}
		return hit;
	}

	/** Knocks the weapon out of a blocker's hands (1.12.2 TacticalManager.tryDisarm) */
	private static void disarm(Player player)
	{
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty())
			return;
		player.drop(held.copy(), true);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1F, 0.5F);
	}

	/** Only what's smaller than itself, and never a cogwork suit */
	private boolean canPickUp(Entity target)
	{
		if (PowerArmour.isWearing(target) || target.isPassenger())
			return false;
		return volume(this) > volume(target);
	}

	private static float volume(Entity entity)
	{
		return entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight();
	}

	@Override
	public boolean killedEntity(net.minecraft.server.level.ServerLevel level, LivingEntity victim)
	{
		if (!isBloodied())
			addRage(-20);
		if (getHealth() < getMaxHealth() * 0.75F)
			heal(5F);
		return super.killedEntity(level, victim);
	}

	// ------------------------------------------------------------------ drops and sounds

	@Override
	protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit)
	{
		super.dropCustomDeathLoot(source, looting, recentlyHit);
		int tier = getTier();
		int sacks = tier > 2 ? 1 : 2 + tier;
		int count = sacks == 1 ? 1 : random.nextInt(looting + sacks + 1);
		Item sack = tier > 2 ? MFRItems.LOOT_SACK_EXQUISITE.get() : tier > 0 ? MFRItems.LOOT_SACK_VALUABLE.get() : MFRItems.LOOT_SACK_COMMON.get();
		for (int i = 0; i < count; i++)
			spawnAtLocation(sack);
		count = random.nextInt(looting + 4) + 1;
		for (int i = 0; i < count; i++)
			spawnAtLocation(MFRItems.RAWHIDE_LARGE.get());
		count = random.nextInt(looting + 2) + 1;
		for (int i = 0; i < count; i++)
			spawnAtLocation(isOnFire() ? Items.COOKED_BEEF : Items.BEEF);
	}

	@Override
	protected SoundEvent getAmbientSound()
	{
		// its own sounds (1.12.2 registered them but used the cow's)
		return MFRSounds.MINOTAUR_SAY.get();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source)
	{
		return MFRSounds.MINOTAUR_HURT.get();
	}

	@Override
	protected SoundEvent getDeathSound()
	{
		return MFRSounds.MINOTAUR_DEATH.get();
	}

	@Override
	public float getVoicePitch()
	{
		return 0.5F;
	}

	// ------------------------------------------------------------------ saving

	@Override
	public void addAdditionalSaveData(CompoundTag tag)
	{
		super.addAdditionalSaveData(tag);
		tag.putInt("Attack", getAttack());
		tag.putInt("Species", getSpecies());
		tag.putInt("Breed", getTier());
		tag.putInt("Rage", getRageVariable());
		tag.putBoolean("CanBreakDoors", canBreakDoors);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag)
	{
		super.readAdditionalSaveData(tag);
		entityData.set(SPECIES, MinotaurBreed.clampSpecies(tag.getInt("Species")));
		entityData.set(TIER, MinotaurBreed.clampTier(tag.getInt("Breed")));
		xpReward = MinotaurBreed.getXp(getSpecies(), getTier());
		setAttack((byte) tag.getInt("Attack"));
		setRage(tag.getInt("Rage"));
		setCanBreakDoors(tag.getBoolean("CanBreakDoors"));
	}
}
