/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.cogwork.CogworkEntity;
import minefantasy.mfr.cogwork.PowerArmour;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * What each dragon's breath does (1.12.2 FireBreath, FrostBreath, PoisonBreath, AshBreath): its damage, what it does
 * to whoever it hits, and to the blocks it passes over.
 */
public enum DragonBreath {
	/** Burns and sets alight; starts fires, melts ice, shatters glass */
	FIRE("fire", MobDamage.FIREBLAST),
	/** Slows and tires; snows over the ground, freezes water, cools lava */
	FROST("frost", MobDamage.FROSTBLAST),
	/** Poisons and sickens, now and then eats into armour; hurts cogwork double */
	POISON("poison", MobDamage.ACIDBLAST),
	/** Chokes through armour (not through a cogwork suit) and blinds */
	ASH("ash", MobDamage.ASHBLAST);

	private final String name;
	private final ResourceKey<DamageType> damage;

	DragonBreath(String name, ResourceKey<DamageType> damage)
	{
		this.name = name;
		this.damage = damage;
	}

	public String getName()
	{
		return name;
	}

	public static DragonBreath byId(int id)
	{
		return id >= 0 && id < values().length ? values()[id] : FROST;
	}

	public String getTexture()
	{
		return "textures/projectile/dragonbreath_" + name + ".png";
	}

	public void hitEntity(DragonBreathEntity breath, Entity target)
	{
		Entity shooter = breath.getOwner();
		float damage = modifyDamage(target, breath.getDamage(), breath);
		if (damage > 0F)
			target.hurt(MobDamage.source(breath.level(), this.damage, breath, shooter), damage);
		if (!(target instanceof LivingEntity living))
			return;
		switch (this)
		{
			case FIRE -> living.setSecondsOnFire(5);
			case FROST ->
			{
				if (living instanceof Player player && Stamina.affects(player))
					Stamina.modify(player, -1F);
				living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
			}
			case POISON ->
			{
				int strength = (int) breath.getDamage();
				living.addEffect(new MobEffectInstance(MobEffects.POISON, 40, strength));
				living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 50, 10));
				if (breath.getBreathRandom().nextInt(10) == 0)
					for (EquipmentSlot slot : EquipmentSlot.values())
					{
						ItemStack stack = living.getItemBySlot(slot);
						if (!stack.isEmpty() && stack.isDamageableItem())
							stack.hurtAndBreak(strength, living, owner -> owner.broadcastBreakEvent(slot));
					}
			}
			case ASH -> living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
		}
	}

	private float modifyDamage(Entity hit, float damage, DragonBreathEntity breath)
	{
		return switch (this)
		{
			case POISON -> hit instanceof CogworkEntity ? damage * 2F : damage;
			case ASH -> hit instanceof LivingEntity living && !PowerArmour.isWearing(living) ? damage / 5F + 1F : 0F;
			default -> damage;
		};
	}

	/**
	 * Breath passing over (every half second, 3x3x3 around it, one block in twenty) or striking a block. In 1.12.2 most
	 * of this checked the wrong block and never happened; here it does what it was meant to.
	 */
	public void hitBlock(Level level, BlockPos pos, DragonBreathEntity breath, boolean impact)
	{
		if (level.isClientSide || !(impact || breath.getBreathRandom().nextInt(20) == 0))
			return;
		BlockState state = level.getBlockState(pos);
		boolean griefing = MobConfig.DRAGON_GRIEF.get() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
		switch (this)
		{
			case FIRE ->
			{
				if (state.isAir() && MobConfig.DRAGON_GRIEF_FIRE.get() && BaseFireBlock.canBePlacedAt(level, pos, Direction.UP))
					level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
				else if (griefing && state.is(BlockTags.ICE) && !state.is(Blocks.PACKED_ICE) && !state.is(Blocks.BLUE_ICE))
					level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
				else if (griefing && state.is(net.minecraftforge.common.Tags.Blocks.GLASS))
				{
					level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1F, 1F);
					level.destroyBlock(pos, false);
				}
			}
			case FROST ->
			{
				if (!MobConfig.DRAGON_GRIEF.get())
					return;
				BlockPos above = pos.above();
				if (level.isEmptyBlock(above) && state.isFaceSturdy(level, pos, Direction.UP))
					level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
				if (!griefing)
					return;
				FluidState fluid = state.getFluidState();
				if (state.is(Blocks.WATER) && fluid.isSource())
					level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
				else if (state.is(Blocks.LAVA))
					level.setBlockAndUpdate(pos, fluid.isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
			}
			default ->
			{
			}
		}
	}
}
