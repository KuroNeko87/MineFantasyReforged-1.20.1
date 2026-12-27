/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.init.MFREntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Hounds (1.12.2 EntityHound): MineFantasy's own dog, a wolf in everything but looks; tamed with a bone, it fights
 * for its owner. Hounds shrug off half of what mobs hit them with. They aren't found in the wild (as in 1.12.2):
 * spawn eggs, structures and breeding.
 */
public class HoundEntity extends Wolf {

	public HoundEntity(EntityType<? extends HoundEntity> type, Level level)
	{
		super(type, level);
	}

	@Override
	public boolean hurt(DamageSource source, float damage)
	{
		Entity direct = source.getDirectEntity();
		if (direct != null && !(direct instanceof Player) && !(direct instanceof AbstractArrow))
			damage = (damage + 1F) / 2F;
		return super.hurt(source, damage);
	}

	@Nullable
	@Override
	public HoundEntity getBreedOffspring(ServerLevel level, AgeableMob mate)
	{
		HoundEntity pup = MFREntities.HOUND.get().create(level);
		if (pup != null && isTame())
		{
			pup.setOwnerUUID(getOwnerUUID());
			pup.setTame(true);
		}
		return pup;
	}

	@Override
	public boolean canMate(net.minecraft.world.entity.animal.Animal other)
	{
		return other instanceof HoundEntity && super.canMate(other);
	}
}
