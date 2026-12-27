/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Attaches, keeps and syncs {@link PlayerData} (1.12.2 PlayerData event handlers + PlayerTickHandler.onPlayerEnterWorld) */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class PlayerDataEvents {

	private PlayerDataEvents() {}

	@SubscribeEvent
	public static void attach(AttachCapabilitiesEvent<Entity> event)
	{
		if (event.getObject() instanceof Player)
		{
			PlayerData.Provider provider = new PlayerData.Provider();
			event.addCapability(PlayerData.ID, provider);
			event.addListener(provider::invalidate);
		}
	}

	/** Everything persists through death and dimension changes (1.12.2 Persistence.ALWAYS) */
	@SubscribeEvent
	public static void clone(PlayerEvent.Clone event)
	{
		Player original = event.getOriginal();
		original.reviveCaps();
		PlayerData.get(event.getEntity()).copyFrom(PlayerData.get(original));
		original.invalidateCaps();
		// fat, eat delay and repeated foods persist always; stamina only through dimension changes (1.12.2
		// IStoredVariable persistence; audit MFR-009)
		copyTag(original, event.getEntity(), minefantasy.mfr.food.FoodData.TAG);
		if (!event.isWasDeath())
			copyTag(original, event.getEntity(), minefantasy.mfr.stamina.Stamina.TAG);
	}

	private static void copyTag(Player from, Player to, String key)
	{
		if (from.getPersistentData().contains(key))
			to.getPersistentData().put(key, from.getPersistentData().getCompound(key).copy());
	}

	@SubscribeEvent
	public static void login(PlayerEvent.PlayerLoggedInEvent event)
	{
		if (!(event.getEntity() instanceof ServerPlayer player))
			return;
		PlayerData data = PlayerData.get(player);
		if (!data.hasReceivedBook())
		{
			data.setReceivedBook();
			if (!player.isCreative() && MFRConfig.get(MFRConfig.GIVE_RESEARCH_BOOK))
				player.getInventory().add(new ItemStack(MFRItems.RESEARCH_BOOK.get()));
		}
		MFRNetwork.syncPlayerData(player);
		minefantasy.mfr.advancement.MFRTriggers.catchUp(player);
	}

	@SubscribeEvent
	public static void respawn(PlayerEvent.PlayerRespawnEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player)
			MFRNetwork.syncPlayerData(player);
	}

	@SubscribeEvent
	public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player)
			MFRNetwork.syncPlayerData(player);
	}

	/** Mod bus */
	public static void registerCapabilities(RegisterCapabilitiesEvent event)
	{
		event.register(PlayerData.class);
	}
}
