/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A thrown bomb or mine: it carries the item it was made from, which says what it's built of */
public abstract class ExplosiveEntity extends Projectile implements ItemSupplier {

	private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(ExplosiveEntity.class, EntityDataSerializers.ITEM_STACK);

	protected int fuse;

	protected ExplosiveEntity(EntityType<? extends ExplosiveEntity> type, Level level)
	{
		super(type, level);
	}

	/** Thrown from the thrower's eyes, the way it faces (1.12.2 constructor) */
	protected void throwFrom(LivingEntity thrower, float force)
	{
		setOwner(thrower);
		setPos(thrower.getX(), thrower.getEyeY() - 0.1D, thrower.getZ());
		shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0F, force, 1F);
	}

	@Override
	protected void defineSynchedData()
	{
		entityData.define(ITEM, ItemStack.EMPTY);
	}

	public void setItem(ItemStack stack)
	{
		entityData.set(ITEM, stack.copyWithCount(1));
	}

	@Override
	public ItemStack getItem()
	{
		return entityData.get(ITEM);
	}

	public Explosive getExplosive()
	{
		return getItem().getItem() instanceof ExplosiveItem item ? item.getExplosive(getItem()) : Explosive.of(getItem());
	}

	/** Falls by the casing's weight, slows in the air and skids to a stop on the ground (1.12.2 onUpdate) */
	protected void moveWithWeight(double groundFriction)
	{
		Vec3 motion = getDeltaMovement().add(0D, -0.04D * getExplosive().casing().weight, 0D);
		move(MoverType.SELF, motion);
		motion = getDeltaMovement().scale(0.98D);
		if (onGround())
			motion = motion.multiply(groundFriction, 1D, groundFriction);
		setDeltaMovement(motion);
	}

	@Override
	public boolean isPickable()
	{
		return isAlive();
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag)
	{
		super.addAdditionalSaveData(tag);
		tag.put("Item", getItem().save(new CompoundTag()));
		tag.putInt("Fuse", fuse);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag)
	{
		super.readAdditionalSaveData(tag);
		setItem(ItemStack.of(tag.getCompound("Item")));
		fuse = tag.getInt("Fuse");
	}
}
