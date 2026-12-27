/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.weapon;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.stamina.Balance;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * MFR melee combat (1.12.2 CombatMechanics and the weapon classes' modifyDamage/onProperHit): parrying, counter
 * attacks, power attacks, weapon specials, material and design banes, injuries.
 * <p>
 * Abilities cost stamina ({@link Stamina}); without it they don't happen, exhausted fighters hit softer, take more,
 * parry worse and recover from parries slower. Heavy weapons throw the wielder's aim off balance ({@link Balance}).
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class CombatEvents {

	public static final String PARRY_COOLDOWN = "MF_Parry_Cooldown";
	public static final String POST_HIT = "MF_PostHit";
	public static final String INJURED = "MF_Injured";
	/** Ticks after a successful parry during which a strike is a counter attack (1.12.2 ParryAnimation, kept on the weapon) */
	public static final String COUNTER_WINDOW = "MF_Counter_Window";
	private static final UUID PARRY_SPEED_UUID = UUID.fromString("7f2b9e4e-0c5d-4a51-8c6b-2a1f3d5e9b77");

	public static final float UNHOLY_BANE = 2F;
	public static final float ORNATE_BANE = 1.5F;
	public static final float DRAGON_BANE = 1.5F;

	/** The parry decided when the attack started, for the hurt that follows (so mobs and nausea roll only once) */
	private static final Map<LivingEntity, Optional<ParryResult>> PENDING = new WeakHashMap<>();

	private CombatEvents() {}

	// ------------------------------------------------------------------ per-entity timers

	private static int getTimer(Entity entity, String key)
	{
		return entity.getPersistentData().getInt(key);
	}

	private static void setTimer(Entity entity, String key, int ticks)
	{
		if (ticks <= 0)
			entity.getPersistentData().remove(key);
		else
			entity.getPersistentData().putInt(key, ticks);
	}

	public static int getParryCooldown(LivingEntity entity)
	{
		return getTimer(entity, PARRY_COOLDOWN);
	}

	public static void setParryCooldown(LivingEntity entity, int ticks)
	{
		setTimer(entity, PARRY_COOLDOWN, ticks);
	}

	/** 1 can counter, 0 is in the counter window without the skill (or with a weapon that can't), -1 not countering */
	public static int canCounter(LivingEntity user, ItemStack weapon)
	{
		if (!(user instanceof Player player) || getTimer(user, COUNTER_WINDOW) <= 0 || !(weapon.getItem() instanceof WeaponItem item))
			return -1;
		return GridRecipe.knowsResearch(player, "counter_attack") && item.getType().stats().canCounter ? 1 : 0;
	}

	@SubscribeEvent
	public static void onLivingTick(LivingEvent.LivingTickEvent event)
	{
		LivingEntity entity = event.getEntity();
		for (String key : new String[] {PARRY_COOLDOWN, POST_HIT, COUNTER_WINDOW})
		{
			int ticks = getTimer(entity, key);
			if (ticks > 0)
				setTimer(entity, key, ticks - 1);
		}
		tickInjury(entity);
		updateParrySpeed(entity);
	}

	/** Parrying slows you less than vanilla item use (1.12.2 "Parry Block Speed Penalty", x 2.5) */
	private static void updateParrySpeed(LivingEntity entity)
	{
		AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null)
			return;
		boolean parrying = entity.isUsingItem() && entity.getUseItem().getItem() instanceof WeaponItem;
		boolean has = speed.getModifier(PARRY_SPEED_UUID) != null;
		double amount = MFRConfig.get(MFRConfig.PARRY_SPEED);
		AttributeModifier current = speed.getModifier(PARRY_SPEED_UUID);
		if (parrying && (!has || current.getAmount() != amount))
		{
			if (has)
				speed.removeModifier(PARRY_SPEED_UUID);
			speed.addTransientModifier(new AttributeModifier(PARRY_SPEED_UUID, "MFR parry speed", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
		}
		else if (!parrying && has)
			speed.removeModifier(PARRY_SPEED_UUID);
	}

	/** Injured or badly hurt (a fifth of max health) creatures limp and bleed (1.12.2 critical limp) */
	private static void tickInjury(LivingEntity entity)
	{
		int injury = getTimer(entity, INJURED);
		if (injury > 0 && !entity.level().isClientSide)
			setTimer(entity, INJURED, injury - 1);
		if (entity instanceof Player player && player.isCreative() || !MFRConfig.get(MFRConfig.CRITICAL_LIMP))
			return;
		if (entity.tickCount - entity.getLastHurtMobTimestamp() <= 200)
			return;
		float lowHealth = entity.getMaxHealth() / 5F;
		if (entity.getHealth() > lowHealth && injury <= 0)
			return;
		RandomSource random = entity.getRandom();
		if (random.nextInt(10) == 0 && entity.onGround() && !entity.isPassenger())
			entity.setDeltaMovement(0, entity.getDeltaMovement().y, 0);
		if (entity.level().isClientSide)
			entity.level().addParticle(DustParticleOptions.REDSTONE, entity.getX() + (random.nextFloat() - 0.5F) / 4F,
					entity.getEyeY() + (random.nextFloat() - 0.5F) / 4F, entity.getZ() + (random.nextFloat() - 0.5F) / 4F, 0, 0, 0);
		else if (entity instanceof Player && entity.getHealth() <= lowHealth / 2 && random.nextInt(200) == 0)
			entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 50));
	}

	// ------------------------------------------------------------------ swinging

	/**
	 * A swing throws the aim of anyone holding a weighted weapon off; a two-handed weapon swung with something in the
	 * other hand throws it far and costs 95 stamina (1.12.2 applyBalance, ItemWeaponMFR.onEntitySwing)
	 */
	@SubscribeEvent
	public static void onSwing(AttackEntityEvent event)
	{
		Player player = event.getEntity();
		if (player.level().isClientSide || !(player.getMainHandItem().getItem() instanceof WeaponItem item))
			return;
		if (!SwingGuard.first(player, SwingGuard.Kind.SWING))
			return;
		if (!item.allowsOffhand(player.getOffhandItem()))
		{
			Balance.throwOffOneHanded((net.minecraft.server.level.ServerPlayer) player);
			if (Stamina.affects(player))
				Stamina.modify(player, -95F);
		}
		float balance = item.getBalance(player);
		if (balance > 0 && !item.isHeavy())
			Balance.throwOff(player, balance);
	}

	// ------------------------------------------------------------------ attack: full parries

	@Nullable
	private static LivingEntity getMeleeAttacker(DamageSource source)
	{
		Entity attacker = source.getEntity();
		return attacker instanceof LivingEntity living && attacker == source.getDirectEntity() ? living : null;
	}

	/** A parry that takes all the damage stops the attack outright */
	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void onAttack(LivingAttackEvent event)
	{
		LivingEntity target = event.getEntity();
		if (target.level().isClientSide)
			return;
		float damage = modifyAttackerDamage(event.getSource(), target, event.getAmount(), false);
		ParryResult parry = checkParry(event.getSource(), target);
		if (parry != null && (parry.evaded() || damage - parry.threshold() <= 0))
		{
			onParry(event.getSource(), target, parry, 0F);
			event.setCanceled(true);
			PENDING.remove(target);
			return;
		}
		PENDING.put(target, Optional.ofNullable(parry));
	}

	// ------------------------------------------------------------------ hurt: the full damage pipeline

	@SubscribeEvent
	public static void onHurt(LivingHurtEvent event)
	{
		LivingEntity target = event.getEntity();
		DamageSource source = event.getSource();
		if (target.level().isClientSide)
			return;
		float damage = modifyAttackerDamage(source, target, event.getAmount(), true);
		if (source.is(DamageTypeTags.IS_EXPLOSION) && target instanceof AbstractSkeleton)
			damage *= 5F;
		if (target instanceof Player player && GridRecipe.knowsResearch(player, "toughness"))
			damage *= 0.9F;
		if (target instanceof Player player && Stamina.affects(player) && !Stamina.isAny(player))
			damage *= minefantasy.mfr.config.MFRConfig.getF(minefantasy.mfr.config.MFRConfig.STAMINA_EXHAUSTED_DAMAGE_TAKEN);
		Optional<ParryResult> pending = PENDING.remove(target);
		ParryResult parry = pending != null ? pending.orElse(null) : checkParry(source, target);
		if (parry != null)
		{
			damage = parry.evaded() ? 0F : Math.max(0F, damage - parry.threshold());
			onParry(source, target, parry, damage);
		}
		if (damage > 0)
		{
			if (target.isSprinting())
				target.setSprinting(false);
			onProperHit(source, target, damage);
		}
		setTimer(target, POST_HIT, 10);
		event.setAmount(damage);
	}

	/**
	 * What the attacker's hit is really worth: baby zombies hit softer, recently hurt mobs half; a sneaking, falling
	 * player lands a power attack (x 4/3, half if they were just hit); then the weapon's own modifiers, counters,
	 * and the banes of silver, ornate and dragonforged weapons. {@code apply} also runs the side effects.
	 */
	private static float modifyAttackerDamage(DamageSource source, LivingEntity target, float damage, boolean apply)
	{
		LivingEntity user = getMeleeAttacker(source);
		if (user == null)
			return damage;
		if (user instanceof Zombie zombie && zombie.isBaby())
			damage *= 0.65F;
		if (user instanceof Player player && canPowerAttack(player, apply))
		{
			if (getTimer(player, POST_HIT) > 0)
				damage /= 2F;
			else
			{
				damage *= 2F / 1.5F;
				if (apply)
					onPowerAttack(player, target);
				if (target instanceof AbstractSkeleton)
				{
					damage *= 1.5F;
					if (apply && user.getRandom().nextInt(2) == 0)
						target.spawnAtLocation(new ItemStack(Items.BONE), 0.5F);
				}
			}
		}
		if (!(user instanceof Player) && user.invulnerableTime > 12)
			damage *= 0.5F;
		if (user instanceof Player player && Stamina.affects(player) && !Stamina.isAny(player))
			damage *= minefantasy.mfr.config.MFRConfig.getF(minefantasy.mfr.config.MFRConfig.STAMINA_EXHAUSTED_DAMAGE_DEALT);
		ItemStack weapon = user.getMainHandItem();
		if (weapon.getItem() instanceof WeaponItem item)
			damage = modifyWeaponDamage(item, weapon, user, target, damage, apply);
		if (!weapon.isEmpty())
			damage *= getBane(weapon, target, apply);
		return damage;
	}

	/**
	 * Sneaking and falling, out of water and off ladders, with the stamina for it: 25 points, half of it scaled by
	 * load (1.12.2 canExecutePower). {@code take} spends it, on the hit itself.
	 */
	private static boolean canPowerAttack(Player player, boolean take)
	{
		if (player.isInWater() || !player.isShiftKeyDown() || player.fallDistance <= 0 || player.onClimbable())
			return false;
		if (!Stamina.affects(player))
			return true;
		float cost = 25F * (Stamina.getDecayModifier(player, true, true) * 0.5F + 0.5F);
		if (!Stamina.isAvailable(player, cost, take))
			return false;
		if (take)
			Stamina.fatigue(player, cost);
		return true;
	}

	/** The target can't parry for a while, the attacker lunges and is briefly weakened (1.12.2 onPowerAttack) */
	private static void onPowerAttack(Player user, LivingEntity target)
	{
		ItemStack weapon = user.getMainHandItem();
		int ticks = weapon.getItem() instanceof WeaponItem item ? item.getType().stats().powerParry : 20;
		if (ticks > getParryCooldown(target))
			setParryCooldown(target, ticks);
		user.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 5));
		user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 10));
		lunge(user, 0.5F, 0F);
		Balance.throwOff(user, 0.5F);
		target.level().playSound(null, target.blockPosition(), MFRSounds.CRITICAL.get(), SoundSource.NEUTRAL, 1F, 1F);
	}

	/** Silver burns the unholy, ornate weapons smite them, dragonforged ones slay dragons (1.12.2 getSpecialModifier) */
	private static float getBane(ItemStack weapon, LivingEntity target, boolean apply)
	{
		String design = weapon.getItem() instanceof WeaponItem item ? item.getDesign().getName() : WeaponDesign.STANDARD.getName();
		return getBane(MaterialHelper.getMain(weapon), design, target, apply);
	}

	/** The banes for a material and design name ("standard", "ornate", "dragonforged"); arrows use their bow's design */
	public static float getBane(CustomMaterial material, String design, LivingEntity target, boolean apply)
	{
		float modifier = 1F;
		if (WeaponDesign.DRAGONFORGED.getName().equals(design) && isDragon(target))
			modifier *= DRAGON_BANE;
		if (WeaponDesign.ORNATE.getName().equals(design) && isUnholy(target))
			modifier *= ORNATE_BANE;
		if (material != CustomMaterialRegistry.NONE && material.getName().equalsIgnoreCase("silver") && isUnholy(target))
		{
			modifier *= UNHOLY_BANE;
			if (apply)
				applyUndeadBane(target);
		}
		return modifier;
	}

	public static boolean isUnholy(LivingEntity entity)
	{
		return entity.getMobType() == net.minecraft.world.entity.MobType.UNDEAD || entity instanceof Witch;
	}

	public static boolean isDragon(LivingEntity entity)
	{
		return entity instanceof EnderDragon || entity.getClass().getSimpleName().contains("Dragon");
	}

	private static void applyUndeadBane(LivingEntity living)
	{
		living.playSound(SoundEvents.GENERIC_BURN, 0.5F, 0.5F);
		living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 2));
		living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 2));
		if (living.getRandom().nextInt(5) == 0)
			living.setSecondsOnFire(3);
	}

	/** The weapon type's modifiers (1.12.2 modifyDamage in ItemWeaponMFR, ItemWaraxe, ItemBattleaxe, ItemSpear, ItemLance) */
	private static float modifyWeaponDamage(WeaponItem item, ItemStack weapon, LivingEntity user, LivingEntity target, float damage, boolean apply)
	{
		int counter = canCounter(user, weapon);
		if (counter == 1)
			damage *= item.getType().stats().counterDamage;
		else if (counter == 0)
			damage *= 0.5F;
		WeaponType type = item.getType();
		if (type.stats().charges)
			return charge(item, weapon, user, target, damage, apply);
		if (type == WeaponType.SPEAR || type == WeaponType.HALBEARD)
		{
			if (user instanceof Player && user.isPassenger() && item.getMountedDamage() > 0
					&& Stamina.tryAbility(user, 10F, apply, true, true, apply))
			{
				if (apply)
					crit(user, target);
				return damage + item.getMountedDamage();
			}
			if (!user.isPassenger() && user.isSprinting())
				return type == WeaponType.HALBEARD ? Math.max(damage / 1.25F, 1F) : damage * 1.25F;
		}
		if (type == WeaponType.LANCE && user.isPassenger())
		{
			float speedCap = 5F;
			float speed = Math.min(speedCap, (float) (Math.hypot(user.zza, user.xxa) * 3.5));
			damage += item.getJoustDamage(weapon) / speedCap * speed;
			if (apply)
			{
				crit(user, target);
				if (target.isPassenger() && speed > speedCap / 2 && speed != speedCap)
					target.stopRiding();
			}
		}
		return damage;
	}

	/** Axes: lunge (sprinting off a drop), charge (sprinting on level ground) or a jump attack (1.12.2 ItemWaraxe) */
	private static float charge(WeaponItem item, ItemStack weapon, LivingEntity user, LivingEntity target, float damage, boolean apply)
	{
		if (!(user instanceof Player player))
			return damage;
		if (player.isSprinting())
		{
			if (player.fallDistance > 0 && Stamina.tryAbility(player, 25F, apply, true, true, apply))
			{
				float fallBonus = Math.min(player.fallDistance, item.getMeleeDamage(weapon)) / 2F;
				if (apply)
				{
					crit(player, target);
					if (!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN))
					{
						target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
						target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 1));
					}
					player.fallDistance -= fallBonus;
				}
				return (damage + Math.max(0F, fallBonus)) * 1.25F;
			}
			if (player.onGround() && Math.abs(player.getY() - target.getY()) <= 0.5
					&& Stamina.tryAbility(player, 10F, apply, true, true, apply))
			{
				if (apply)
				{
					crit(player, target);
					if (!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN))
					{
						target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3));
						target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
					}
				}
				return damage * 1.25F;
			}
		}
		else if (player.fallDistance > 0 && !player.onClimbable() && Stamina.tryAbility(player, 2F, apply, true, true, apply))
		{
			if (apply)
				crit(player, target);
			return damage * 1.25F;
		}
		return damage;
	}

	private static void crit(LivingEntity user, Entity target)
	{
		if (user instanceof Player player)
			player.crit(target);
	}

	// ------------------------------------------------------------------ parrying

	private record ParryResult(ItemStack weapon, WeaponItem item, float threshold, boolean evaded) {}

	/**
	 * Whether the defender parries this: holding right-click with an MFR weapon (or with the auto parry skill, at half
	 * the arc), not on cooldown, facing the attacker within the weapon's arc; magic, armour-bypassing damage and
	 * explosions can't be parried. Mobs holding MFR weapons sometimes parry too. The weapon takes damage up to its
	 * melee damage times its parry modifier (1.12.2 TacticalManager.canParry, CombatMechanics.onUserHit).
	 */
	@Nullable
	private static ParryResult checkParry(DamageSource source, LivingEntity user)
	{
		ItemStack weapon = user.getMainHandItem();
		if (!(weapon.getItem() instanceof WeaponItem item) || !item.getType().stats().canParry)
			return null;
		if (source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.MAGIC)
				|| source.is(DamageTypes.INDIRECT_MAGIC))
			return null;
		Entity attacker = source.getEntity();
		if (attacker == null || getParryCooldown(user) > 0)
			return null;
		boolean autoParry = false;
		RandomSource random = user.getRandom();
		if (user instanceof Player player)
		{
			boolean blocking = player.isUsingItem() && player.getUseItem() == weapon;
			autoParry = !blocking && GridRecipe.knowsResearch(player, "auto_parry");
			if (!blocking && !autoParry)
				return null;
		}
		else if (!(user instanceof Mob) || !(item.getType().stats().mobsParry || random.nextFloat() < 0.2F) || random.nextInt(5) != 0)
			return null;
		MobEffectInstance nausea = user.getEffect(MobEffects.CONFUSION);
		if (nausea != null && random.nextInt(nausea.getAmplifier() + 2) != 0)
			return null;
		boolean projectile = source.is(DamageTypeTags.IS_PROJECTILE);
		float arc = 30F;
		if (projectile)
			arc = (user instanceof Player ? arc : 0F) * 0.25F;
		if (user instanceof Zombie && !(user instanceof ZombifiedPiglin))
			arc *= 2;
		WeaponType.Stats stats = item.getType().stats();
		arc *= user.isShiftKeyDown() && stats.parryAngleSneaking > 0 ? stats.parryAngleSneaking : stats.parryAngle;
		if (projectile)
			arc *= 0.75F;
		arc *= highGround(user, attacker, 1.5F);
		// Piercing blows are harder to parry, and so is anything in bulky armour
		arc = ArmourCalculator.adjustForSource(source, arc, new float[] {1F, 1F, 0.5F});
		if (autoParry)
			arc *= 0.5F;
		arc *= ArmourCalculator.getParryModifier(user);
		if (arc <= 0 || Math.abs(hitAngle(attacker, user)) >= arc)
			return null;
		float threshold = item.getMeleeDamage(weapon) * (user instanceof Player ? stats.parryDamagePlayer : stats.parryDamageMob);
		threshold *= highGround(user, attacker, 1.15F);
		if (!Stamina.isAny(user))
			threshold *= 0.5F;
		boolean evaded = !projectile && attacker == source.getDirectEntity() && canEvade(user);
		return new ParryResult(weapon, item, threshold, evaded);
	}

	/** Blocker above the attacker parries better, below worse (1.12.2 getHighgroundModifier) */
	private static float highGround(Entity target, Entity hitter, float value)
	{
		if (target.getY() > hitter.getY() + 0.5)
			return value;
		if (target.getY() < hitter.getY() - 0.5)
			return 1F / value;
		return 1F;
	}

	/** Angle of the attacker from where the defender faces, -180..180 (1.12.2 calculateHitAngle) */
	private static float hitAngle(Entity attacker, LivingEntity defender)
	{
		double x = attacker.getX() - defender.getX();
		double z = attacker.getZ() - defender.getZ();
		if (x * x + z * z < 1.0E-4)
			return 0F;
		return Mth.wrapDegrees((float) (Math.atan2(z, x) * 180.0 / Math.PI) - defender.getYRot() - 90F);
	}

	/**
	 * Sneaking players with the parry pro skill evade a parried blow entirely, for 10 stamina (30 in the air) (1.12.2
	 * canEvade)
	 */
	private static boolean canEvade(LivingEntity user)
	{
		if (user instanceof Player player)
			return GridRecipe.knowsResearch(player, "parry_pro") && player.isShiftKeyDown()
					&& Stamina.tryAbility(player, player.onGround() ? 10F : 30F);
		return false;
	}

	/** @param remaining the damage that gets through (1.12.2 wore weapons by that, not by what they stopped) */
	private static void onParry(DamageSource source, LivingEntity user, ParryResult parry, float remaining)
	{
		Entity attacker = source.getEntity();
		ItemStack weapon = parry.weapon();
		WeaponItem item = parry.item();
		user.invulnerableTime = 20;
		user.hurtTime = 0;
		{
			int wear = switch (item.getType().stats().parryWear)
			{
				case ONE -> 1;
				case TWO -> 2;
				case DAMAGE -> (int) remaining;
				case DOUBLE -> (int) (remaining * 2F);
			};
			if (wear > 0)
				weapon.hurtAndBreak(wear, user, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
			if (item.isTraining() && user instanceof Player player && user.getRandom().nextInt(30) == 0)
				player.giveExperiencePoints(1);
		}
		if (parry.evaded() && attacker != null)
		{
			float push = attacker.isSprinting() ? 4F : 2.5F;
			attacker.setSprinting(false);
			lunge(attacker, push, 0F);
			lunge(user, 3F, 0F);
		}
		int ticks = ArmourCalculator.modifyParryCooldown(user, item.getType().stats().parryTime);
		if (!Stamina.isAny(user))
			ticks *= 3;
		if (user instanceof Player player && attacker != null && Stamina.affects(player))
		{
			float fatigue = highGround(user, attacker, 2F) * (remaining + 1F) * 5F * item.getType().stats().parryFatigue;
			Stamina.fatigue(player, fatigue * Stamina.getDecayModifier(player, true, true));
		}
		if (item.getType() == WeaponType.SPEAR)
			Balance.throwOff(user, item.getBalance(user));
		if (ticks > getParryCooldown(user))
			setParryCooldown(user, ticks);
		playParrySound(user, item);
		if (user instanceof Player player)
		{
			player.stopUsingItem();
			setTimer(player, COUNTER_WINDOW, 40);
		}
	}

	private static void playParrySound(LivingEntity user, @Nullable WeaponItem item)
	{
		Level level = user.level();
		RandomSource random = user.getRandom();
		if (item != null && item.getDesign() == WeaponDesign.TRAINING)
			level.playSound(null, user.blockPosition(), MFRSounds.WOOD_PARRY.get(), SoundSource.NEUTRAL, 1F, 1F);
		else if (item != null && item.getDesign() == WeaponDesign.STONE)
			level.playSound(null, user.blockPosition(), MFRSounds.WOOD_PARRY.get(), SoundSource.NEUTRAL, 1F, 0.5F);
		else if (item != null && item.getType().stats().parrySound > 0)
			level.playSound(null, user.blockPosition(), MFRSounds.WOOD_PARRY.get(), SoundSource.NEUTRAL, 1F, item.getType().stats().parrySound);
		else if (item != null && item.getType().stats().parrySound < 0)
		{
			float pitch = -item.getType().stats().parrySound + (item.getType() == WeaponType.DAGGER ? random.nextFloat() * 0.5F : 0F);
			level.playSound(null, user.blockPosition(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.NEUTRAL, 1F, pitch);
		}
		else
			level.playSound(null, user.blockPosition(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.NEUTRAL, 1F,
					1.25F + random.nextFloat() * 0.5F);
	}

	// ------------------------------------------------------------------ after a hit lands

	/** Weapon specials, knockback, combat XP and the hit sound (1.12.2 onOfficialHit, onWeaponHit) */
	private static void onProperHit(DamageSource source, LivingEntity target, float damage)
	{
		LivingEntity user = getMeleeAttacker(source);
		if (user == null)
			return;
		ItemStack weapon = user.getMainHandItem();
		boolean firstHit = SwingGuard.first(user, SwingGuard.Kind.HIT);
		if (user instanceof Player player && firstHit)
			Stamina.onHit(player, highGround(target, user, 1.5F));
		if (weapon.getItem() instanceof WeaponItem item)
		{
			if (item.isHeavy() && firstHit)
				Balance.throwOff(user, item.getBalance(user));
			weaponEffects(item, weapon, user, target, damage);
			float knockback = item.getType().stats().knockback;
			if (knockback != 0)
				knockback(target, user, knockback, 0F);
			if (MFRConfig.get(MFRConfig.HIT_SOUNDS))
				playHitSound(item, target);
		}
		if (user instanceof Player player && damage >= 5F)
			Skills.addXP(player, Skill.COMBAT, (int) (damage / 5F));
	}

	private static void weaponEffects(WeaponItem item, ItemStack weapon, LivingEntity user, LivingEntity target, float damage)
	{
		RandomSource random = user.getRandom();
		WeaponType.Stats stats = item.getType().stats();
		if (stats.injuryRange > 0 && random.nextFloat() < 0.05F && damage > 0)
			setTimer(target, INJURED, stats.injuryMin + random.nextInt(stats.injuryRange));
		switch (item.getType())
		{
			case MACE ->
			{
				if (random.nextInt(5) == 0)
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
			}
			case WARHAMMER ->
			{
				if (random.nextInt(5) == 0)
				{
					target.level().explode(user, target.getX(), target.getY(), target.getZ(), 0F, Level.ExplosionInteraction.NONE);
					knockback(target, user, 2F, 1.5F);
					target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 10));
					target.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1));
				}
			}
			case KATANA ->
			{
				if (user.getDeltaMovement().y < 0 && !user.onGround() && (user instanceof Player || user.isShiftKeyDown())
						&& Stamina.tryAbility(user, 40F))
					cleave(user, target, damage);
			}
			default ->
			{
			}
		}
		if (item.isTraining() && user instanceof Player player && random.nextInt(50) == 0)
			player.giveExperiencePoints(1);
	}

	/** Katana falling strike: everyone around is knocked back and slowed, the target's armour is torn (1.12.2 hurtInRange) */
	private static void cleave(LivingEntity user, LivingEntity target, float damage)
	{
		for (Entity hit : user.level().getEntities(user, user.getBoundingBox().inflate(4)))
		{
			if (!user.hasLineOfSight(hit))
				continue;
			knockback(hit, user, 1.5F, 0.2F);
			if (hit instanceof LivingEntity living)
			{
				if (user.level() instanceof ServerLevel server)
					server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
							hit.getX(), hit.getEyeY(), hit.getZ(), 4, 0.25, 0.25, 0.25, 0.1);
				living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
			}
		}
		int armourDamage = (int) (damage * 10F);
		for (ItemStack armour : target.getArmorSlots())
			if (!armour.isEmpty() && armour.isDamageableItem())
				armour.hurtAndBreak(Math.max(1, armourDamage / 4), target, entity -> {});
		user.setShiftKeyDown(false);
	}

	private static void playHitSound(WeaponItem item, LivingEntity target)
	{
		boolean blade = item.getType().stats().weaponClass.getSound().equals("blade");
		SoundEvent sound = switch (item.getDesign())
		{
			case TRAINING -> blade ? MFRSounds.HIT_BLADE_WOOD.get() : MFRSounds.HIT_BLUNT_WOOD.get();
			case STONE -> blade ? MFRSounds.HIT_BLADE_STONE.get() : MFRSounds.HIT_BLUNT_STONE.get();
			default -> blade ? MFRSounds.HIT_BLADE_METAL.get() : MFRSounds.HIT_BLUNT_METAL.get();
		};
		target.level().playSound(null, target.getX(), target.getY(), target.getZ(), sound, SoundSource.NEUTRAL, 1F, 1F);
	}

	/** Pushes the target away along the source's facing (1.12.2 TacticalManager.knockbackEntity) */
	public static void knockback(Entity target, Entity source, float power, float height)
	{
		float yaw = source.getYRot() * (float) Math.PI / 180F;
		target.push(-Mth.sin(yaw) * power * 0.5F, height, Mth.cos(yaw) * power * 0.5F);
		target.hurtMarked = true;
	}

	/** Pushes an entity forward along its own facing (1.12.2 TacticalManager.lungeEntity) */
	public static void lunge(Entity entity, float power, float height)
	{
		float yaw = entity.getYRot() * (float) Math.PI / 180F;
		entity.push(-Mth.sin(yaw) * power * 0.5F, height, Mth.cos(yaw) * power * 0.5F);
		entity.hurtMarked = true;
	}
}
