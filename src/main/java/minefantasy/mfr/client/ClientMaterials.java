/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.material.CustomMaterialRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of the material sync (MFR-025): the server's table replaces the client's own while connected, and the
 * client's own table comes back on leaving, so nothing carries over to the next server or to singleplayer. The
 * integrated server already shares its table with the client, so its packet only refreshes the creative tabs.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT)
public final class ClientMaterials {

	private ClientMaterials() {}

	public static void received(CustomMaterialRegistry.SyncPacket packet)
	{
		Minecraft mc = Minecraft.getInstance();
		if (!mc.isLocalServer())
			packet.install();
		rebuildTabs(mc);
	}

	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event)
	{
		CustomMaterialRegistry.restoreLocal();
	}

	/** The mod's tabs list one entry per material: rebuild them, and the search tab that collects them */
	private static void rebuildTabs(Minecraft mc)
	{
		if (mc.player == null || mc.level == null)
			return;   // built when the creative inventory first opens
		CreativeModeTab.ItemDisplayParameters parameters = new CreativeModeTab.ItemDisplayParameters(mc.player.connection.enabledFeatures(),
				mc.options.operatorItemsTab().get() && mc.player.canUseGameMasterBlocks(), mc.level.registryAccess());
		for (var tab : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet())
			if (tab.getKey().location().getNamespace().equals(MineFantasyReforged.MOD_ID))
				tab.getValue().buildContents(parameters);
		CreativeModeTab search = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.SEARCH);
		if (search != null)
		{
			search.buildContents(parameters);
			search.rebuildSearchTree();
		}
	}
}
