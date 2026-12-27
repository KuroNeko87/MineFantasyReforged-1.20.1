/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFREntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dragons visiting players (1.12.2 PlayerTickHandler.tickDragonSpawner and spawnDragon). Every spawn interval each
 * player out under open sky in a listed dimension has a chance of a dragon arriving 64 blocks overhead. Killing
 * dragons earns "dragon points" that bring older, more frequent dragons; being killed by one loses a point.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class DragonSpawner {

	private static final String KILLS = "MF_DragonKills";

	private DragonSpawner() {}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level))
			return;
		if (level.getDifficulty() == Difficulty.PEACEFUL
				|| !MobConfig.DRAGON_DIMENSIONS.get().contains(level.dimension().location().toString()))
			return;
		int interval = MobConfig.DRAGON_INTERVAL.get();
		float chance = MobConfig.DRAGON_CHANCE.get().floatValue();
		int points = getPoints(player);
		if (points >= 100)
			interval /= 2;
		if (points >= 50)
			chance *= 2F;
		if (level.getGameTime() % Math.max(1, interval) == 0 && player.getRandom().nextFloat() * 100F < chance)
			spawnDragon(player, 64);
	}

	/** A dragon of the age the player's record earns, 64 blocks up, if the sky over them is open */
	public static void spawnDragon(Player player, int offset)
	{
		if (!(player.level() instanceof ServerLevel level) || !canSpawnOver(player))
			return;
		DragonEntity dragon = MFREntities.DRAGON.get().create(level);
		if (dragon == null)
			return;
		dragon.moveTo(player.getX(), player.getY() + offset, player.getZ(), player.getRandom().nextFloat() * 360F, 0F);
		dragon.setDragon(getTier(player));
		level.addFreshEntity(dragon);
		dragon.disengage(100);
		level.playSound(null, dragon.getX(), dragon.getY() - 16D, dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3F, 1.5F);
		if (MobConfig.DRAGON_MESSAGE.get())
		{
			Component message = Component.translatable("event.dragonnear.name").withStyle(ChatFormatting.GOLD);
			for (ServerPlayer near : level.players())
				if (near.distanceTo(player) < 256F)
					near.sendSystemMessage(message);
		}
	}

	private static boolean canSpawnOver(Player player)
	{
		BlockPos pos = player.blockPosition();
		for (int x = -3; x <= 3; x++)
			for (int z = -3; z <= 3; z++)
				if (!player.level().canSeeSky(pos.offset(x, 0, z)))
					return false;
		return true;
	}

	/** Young until 5 points, then mostly adults, matures from 15, elders from 50, an ancient now and then past 75 (1.12.2 getDragonTier) */
	public static int getTier(Player player)
	{
		int kills = getPoints(player);
		var random = player.getRandom();
		if (kills < 5)
			return 0;
		if (kills < 10)
			return random.nextInt(5) == 0 ? 0 : 1;
		if (kills < 15)
			return random.nextInt(10) == 0 ? 0 : 1;
		if (kills < 25)
		{
			if (random.nextInt(20) == 0)
				return 0;
			return random.nextInt(10) == 0 ? 2 : 1;
		}
		if (kills < 35)
			return random.nextInt(4) == 0 ? 2 : 1;
		if (kills < 50)
			return random.nextInt(2) == 0 ? 2 : 1;
		if (kills > 75)
		{
			if (random.nextInt(100) == 0)
				return 4;
			return random.nextInt(2) == 0 ? 3 : 2;
		}
		if (random.nextInt(10) == 0)
			return 1;
		return random.nextInt(5) == 0 ? 3 : 2;
	}

	private static CompoundTag data(Player player)
	{
		CompoundTag persistent = player.getPersistentData();
		if (!persistent.contains(Player.PERSISTED_NBT_TAG))
			persistent.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
		return persistent.getCompound(Player.PERSISTED_NBT_TAG);
	}

	public static int getPoints(Player player)
	{
		return data(player).getInt(KILLS);
	}

	public static void addPoints(Player player, int points)
	{
		data(player).putInt(KILLS, Math.max(0, getPoints(player) + points));
	}

	@SubscribeEvent
	public static void onDeath(LivingDeathEvent event)
	{
		if (event.getEntity().level().isClientSide)
			return;
		if (event.getEntity() instanceof DragonEntity && event.getSource().getEntity() instanceof Player killer)
			addPoints(killer, 1);
		if (event.getEntity() instanceof Player player && event.getSource().getEntity() instanceof DragonEntity)
			addPoints(player, -1);
	}
}
