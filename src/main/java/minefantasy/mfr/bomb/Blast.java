/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * An MFR blast (1.12.2 EntityBomb.explode): the bang and smoke of an explosion that breaks nothing, then damage to
 * every living thing within the radius, full in the inner half and fading to nothing at the edge (obsidian casings
 * hit full strength all the way out). Fire fillings set the victims alight. Shrapnel and fire fillings throw out
 * a burst of fragments.
 */
public final class Blast {

	public static final ResourceKey<DamageType> BOMB = ResourceKey.create(Registries.DAMAGE_TYPE, MineFantasyReforged.id("bomb"));
	public static final ResourceKey<DamageType> BOMB_FIRE = ResourceKey.create(Registries.DAMAGE_TYPE, MineFantasyReforged.id("bomb_fire"));

	private Blast() {}

	public static DamageSource source(Level level, boolean fire, Entity bomb, @Nullable Entity owner)
	{
		return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(fire ? BOMB_FIRE : BOMB),
				bomb, owner);
	}

	/**
	 * @param falloff   whether damage fades over the outer half of the radius
	 * @param stuckTo   what a sticky bomb is riding: it takes half again as much
	 * @param direct    what an exploding arrow hit: it takes the full blast wherever it stands
	 */
	public static void explode(Level level, Entity bomb, @Nullable Entity owner, Vec3 pos, float damage, double radius,
			Explosive.Filling filling, boolean falloff, @Nullable Entity stuckTo, @Nullable Entity direct)
	{
		if (level.isClientSide)
			return;
		level.explode(bomb, pos.x, pos.y, pos.z, 0F, Level.ExplosionInteraction.NONE);
		boolean fire = filling == Explosive.Filling.FIRE;
		AABB area = new AABB(pos, pos).inflate(Math.max(radius * 2D, 1D), Math.max(radius, 1D), Math.max(radius * 2D, 1D));
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area))
		{
			double distance = target.position().distanceTo(pos);
			if (target != direct && distance >= radius)
				continue;
			float hit = damage;
			// 1.12.2 had this upside down: nothing just past half the radius, full damage at the very edge
			if (falloff && target != direct && distance > radius / 2D)
				hit *= (float) (1D - Math.min(1D, (distance - radius / 2D) / (radius / 2D)));
			if (target == stuckTo)
				hit *= 1.5F;
			if (hit <= 0F)
				continue;
			if (target.hurt(source(level, fire, bomb, owner), hit) && fire)
				target.setSecondsOnFire(5);
		}
		if (filling != Explosive.Filling.BASIC && level instanceof ServerLevel server)
		{
			// 1.12.2's shrapnel entities only flew for half a second and hurt nothing: a burst of fragments instead
			server.sendParticles(fire ? ParticleTypes.FLAME : ParticleTypes.SMOKE, pos.x, pos.y + 0.5D, pos.z, 24, 0.3D, 0.3D, 0.3D, 0.25D);
			server.sendParticles(ParticleTypes.CRIT, pos.x, pos.y + 0.5D, pos.z, 16, 0.2D, 0.2D, 0.2D, 0.6D);
		}
	}
}
