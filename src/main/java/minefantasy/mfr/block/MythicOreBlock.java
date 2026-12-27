/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.config.MFRConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import minefantasy.mfr.init.MFRSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mythic ore (1.12.2 BlockMythicOre): hums at a rate that speeds up as a player gets closer,
 * optionally telling nearby players which way it is.
 */
public class MythicOreBlock extends Block {

	public MythicOreBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved)
	{
		super.onPlace(state, level, pos, oldState, moved);
		if (!level.isClientSide && !oldState.is(this))
			level.scheduleTick(pos, this, idleDelay(level.random));
	}

	/** Worldgen places blocks without onPlace: random ticks (re)start the hum for generated ore */
	@Override
	public boolean isRandomlyTicking(BlockState state)
	{
		return true;
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		if (!level.getBlockTicks().hasScheduledTick(pos, this))
			level.scheduleTick(pos, this, idleDelay(random));
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		if (MFRConfig.mythicOreMessage())
		{
			for (Player player : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(pos).inflate(10)))
			{
				Direction direction = Direction.getNearest(
						(float) (pos.getX() + 0.5 - player.getX()),
						(float) (pos.getY() + 0.5 - player.getEyeY()),
						(float) (pos.getZ() + 0.5 - player.getZ()));
				Component where = switch (direction)
				{
					case DOWN -> Component.translatable("message.below");
					case UP -> Component.translatable("message.above");
					default -> Component.translatable("message.definite_article").append(" " + direction.getName().toUpperCase());
				};
				player.displayClientMessage(Component.translatable("message.mythic_ore_sound", where), true);
			}
		}
		level.playSound(null, pos, MFRSounds.MYTHIC_ORE.get(), SoundSource.NEUTRAL, 0.25F, random.nextFloat() * 0.4F + 1.1F);

		Player closest = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, false);
		int delay = closest != null
				? ((int) Math.sqrt(closest.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) + 1) * (random.nextInt(15) + 15)
				: idleDelay(random);
		level.scheduleTick(pos, this, delay);
	}

	private static int idleDelay(RandomSource random)
	{
		return random.nextInt(120) + 80;
	}
}
