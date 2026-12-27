/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.archery;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.weapon.CombatEvents;
import minefantasy.mfr.weapon.WeaponDesign;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A flying MFR arrow or bolt (1.12.2 EntityArrowMFR). It carries the arrow item it was made from: its metal sets the
 * damage (times the bow's), how heavy it flies, its damage type against armour and how likely it is to break on a
 * block. Arrows from dragonforged bows set what they hit alight; silver and ornate ones bane the undead.
 */
public class MFRArrowEntity extends AbstractArrow {

	private static final EntityDataAccessor<ItemStack> ARROW = SynchedEntityData.defineId(MFRArrowEntity.class, EntityDataSerializers.ITEM_STACK);
	/** 1.12.2 Constants.MFR_BOW_DAMAGE_TAG */
	private static final String BOW_DAMAGE = "MF_Bow_Damage";

	/** The bow's damage multiplier, 1 for crossbows and vanilla bows */
	private float bowDamage = 1F;
	/** How much of a full draw the shot had (1.12.2 firepower) */
	private float firepower = 1F;
	/** The Power enchantment's bonus (1.12.2 power, only crossbows set it there) */
	private float power = 1F;
	private String design = WeaponDesign.STANDARD.getName();
	/** Bomb arrows and bolts: what goes off when they hit (M7b) */
	@org.jetbrains.annotations.Nullable
	private minefantasy.mfr.bomb.Explosive explosive;

	public MFRArrowEntity(EntityType<? extends MFRArrowEntity> type, Level level)
	{
		super(type, level);
	}

	public MFRArrowEntity(Level level, LivingEntity shooter, ItemStack arrow)
	{
		super(MFREntities.ARROW.get(), shooter, level);
		setArrow(arrow);
	}

	public MFRArrowEntity(Level level, double x, double y, double z, ItemStack arrow)
	{
		super(MFREntities.ARROW.get(), x, y, z, level);
		setArrow(arrow);
	}

	@Override
	protected void defineSynchedData()
	{
		super.defineSynchedData();
		entityData.define(ARROW, ItemStack.EMPTY);
	}

	public void setArrow(ItemStack arrow)
	{
		entityData.set(ARROW, arrow.copyWithCount(1));
	}

	public ItemStack getArrow()
	{
		return entityData.get(ARROW);
	}

	/** Set by MFR bows: their damage and design (1.12.2 modifyArrow) */
	public void setBow(float damage, String design)
	{
		this.bowDamage = damage;
		this.design = design;
	}

	public void setFirepower(float firepower)
	{
		this.firepower = firepower;
	}

	public void setPower(float power)
	{
		this.power = power;
	}

	/** Makes it a bomb arrow: it bursts on whatever it hits and can't be picked up (1.12.2 setBombStats) */
	public void setExplosive(minefantasy.mfr.bomb.Explosive explosive)
	{
		this.explosive = explosive;
		pickup = Pickup.DISALLOWED;
	}

	private void burst(@org.jetbrains.annotations.Nullable Entity direct)
	{
		if (!level().isClientSide && explosive != null)
			minefantasy.mfr.bomb.Blast.explode(level(), this, getOwner(), position(), explosive.getArrowDamage(), explosive.getArrowRange(),
					explosive.filling(), true, null, direct);
		discard();
	}

	private ArrowType getArrowType()
	{
		return getArrow().getItem() instanceof MFRArrowItem item ? item.getArrowType() : ArrowType.NORMAL;
	}

	/** The arrow's damage times the bow's, the draw and Power (1.12.2 getHitDamage x firepower) */
	public float getHitDamage()
	{
		float damage = getArrow().getItem() instanceof MFRArrowItem item ? item.getArrowDamage(getArrow()) : 2F;
		return Math.max(0.1F, damage * bowDamage * firepower * power);
	}

	/** Cutting, blunt, piercing against armour */
	public float[] getDamageRatio()
	{
		return getArrowType().getRatio();
	}

	public float getPenetration()
	{
		return getArrowType().getPenetration();
	}

	@Override
	protected ItemStack getPickupItem()
	{
		ItemStack arrow = getArrow();
		return arrow.isEmpty() ? ItemStack.EMPTY : arrow.copy();
	}

	// ------------------------------------------------------------------ flight

	/** Heavier heads drop faster: undo the vanilla gravity and apply MFR's (1.12.2 onUpdate) */
	@Override
	public void tick()
	{
		super.tick();
		if (!inGround && !isNoGravity() && getArrow().getItem() instanceof MFRArrowItem item)
		{
			float gravity = item.getGravity(getArrow());
			Vec3 motion = getDeltaMovement();
			setDeltaMovement(motion.x, motion.y + 0.05D - 0.05D * gravity, motion.z);
		}
	}

	@Override
	protected SoundEvent getDefaultHitGroundSoundEvent()
	{
		return MFRSounds.ARROW_HIT.get();
	}

	@Override
	protected void onHitEntity(EntityHitResult result)
	{
		Entity target = result.getEntity();
		if (explosive != null)
		{
			burst(target);
			return;
		}
		float damage = getHitDamage();
		if (target instanceof LivingEntity living)
			damage *= CombatEvents.getBane(MaterialHelper.getMain(getArrow()), design, living, true);
		if (isCritArrow())
			damage *= random.nextFloat() * 0.5F + 1F;
		Entity owner = getOwner();
		DamageSource source = damageSources().arrow(this, owner == null ? this : owner);
		if (owner instanceof LivingEntity shooter)
			shooter.setLastHurtMob(target);
		boolean enderman = target.getType() == EntityType.ENDERMAN;
		int fire = target.getRemainingFireTicks();
		if (isOnFire() && !enderman)
			target.setSecondsOnFire(5);

		if (target.hurt(source, damage))
		{
			if (enderman)
				return;
			if (target instanceof LivingEntity living)
			{
				if (!level().isClientSide)
					living.setArrowCount(living.getArrowCount() + 1);
				if (getKnockback() > 0)
				{
					Vec3 push = getDeltaMovement().multiply(1D, 0D, 1D).normalize().scale(getKnockback() * 0.6D);
					if (push.lengthSqr() > 0D)
						living.push(push.x, 0.1D, push.z);
				}
				if (!level().isClientSide && owner instanceof LivingEntity shooter)
				{
					EnchantmentHelper.doPostHurtEffects(living, shooter);
					EnchantmentHelper.doPostDamageEffects(shooter, living);
				}
				doPostHurtEffects(living);
				// Dragonforged bows: the target catches fire for as long as the hit was hard, twice that if burning
				if (WeaponDesign.DRAGONFORGED.getName().equals(design))
					living.setSecondsOnFire((int) (damage * (isOnFire() ? 2F : 1F)));
				if (living != owner && living instanceof Player && owner instanceof ServerPlayer player && !isSilent())
					player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.ARROW_HIT_PLAYER, 0F));
			}
			playHitSound();
			discard();
		}
		else
		{
			target.setRemainingFireTicks(fire);
			setDeltaMovement(getDeltaMovement().scale(-0.1D));
			setYRot(getYRot() + 180F);
			yRotO += 180F;
			if (!level().isClientSide && getDeltaMovement().lengthSqr() < 1.0E-7D)
			{
				if (pickup == Pickup.ALLOWED)
					spawnAtLocation(getPickupItem(), 0.1F);
				discard();
			}
		}
	}

	private void playHitSound()
	{
		float pitch = 1.2F / (random.nextFloat() * 0.2F + 0.9F);
		if (getArrowType() == ArrowType.BROADHEAD)
			pitch *= 0.75F;
		playSound(MFRSounds.ARROW_HIT.get(), 1F, pitch);
	}

	/** Arrows can break on blocks; the weaker the head the likelier (1.12.2 didArrowBreak) */
	@Override
	protected void onHitBlock(BlockHitResult result)
	{
		if (explosive != null)
		{
			burst(null);
			return;
		}
		super.onHitBlock(result);
		if (level().isClientSide || pickup != Pickup.ALLOWED || !MFRConfig.get(MFRConfig.ARROWS_BREAK_GROUND))
			return;
		if (getArrow().getItem() instanceof MFRArrowItem item
				&& random.nextFloat() < item.getBreakChance(getArrow()) * MFRConfig.getF(MFRConfig.ARROW_BREAK_MOD))
		{
			playSound(SoundEvents.ITEM_BREAK, 1F, 1F);
			discard();
		}
	}

	// ------------------------------------------------------------------ saving

	@Override
	public void addAdditionalSaveData(CompoundTag tag)
	{
		super.addAdditionalSaveData(tag);
		tag.put("MF_ArrowItem", getArrow().save(new CompoundTag()));
		tag.putFloat(BOW_DAMAGE, bowDamage);
		tag.putFloat("firepower", firepower);
		tag.putFloat("power", power);
		tag.putString("Design", design);
		if (explosive != null)
		{
			tag.putString("BombFilling", explosive.filling().name);
			tag.putString("BombPowder", explosive.powder().name);
		}
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag)
	{
		super.readAdditionalSaveData(tag);
		setArrow(ItemStack.of(tag.getCompound("MF_ArrowItem")));
		bowDamage = tag.contains(BOW_DAMAGE) ? tag.getFloat(BOW_DAMAGE) : 1F;
		firepower = tag.contains("firepower") ? tag.getFloat("firepower") : 1F;
		power = tag.contains("power") ? tag.getFloat("power") : 1F;
		design = tag.contains("Design") ? tag.getString("Design") : WeaponDesign.STANDARD.getName();
		if (tag.contains("BombFilling"))
			explosive = new minefantasy.mfr.bomb.Explosive(minefantasy.mfr.bomb.Explosive.Casing.CERAMIC,
					minefantasy.mfr.bomb.Explosive.Filling.of(tag.getString("BombFilling")), minefantasy.mfr.bomb.Explosive.Fuse.BASIC,
					minefantasy.mfr.bomb.Explosive.Powder.of(tag.getString("BombPowder")), false);
	}
}
