/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRMenus;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.init.MFRTabs;
import minefantasy.mfr.init.MFRWorldgen;
import minefantasy.mfr.knowledge.KnowledgeRegistry;
import minefantasy.mfr.knowledge.PlayerDataEvents;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(MineFantasyReforged.MOD_ID)
public class MineFantasyReforged {

	public static final String MOD_ID = "minefantasyreforged";
	public static final Logger LOG = LoggerFactory.getLogger("MineFantasyReforged");

	public MineFantasyReforged()
	{
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

		MFRConfig.register();
		// Custom materials are data (JSON) but have to be known before items exist: same as 1.12.2 preInit
		CustomMaterialRegistry.load();
		KnowledgeRegistry.load();

		MFRBlocks.BLOCKS.register(modBus);
		MFRItems.ITEMS.register(modBus);
		MFRTabs.TABS.register(modBus);
		MFRRecipes.register(modBus);
		MFRWorldgen.register(modBus);
		MFRSounds.SOUNDS.register(modBus);
		MFRBlockEntities.BLOCK_ENTITIES.register(modBus);
		MFRMenus.MENUS.register(modBus);
		MFREntities.ENTITIES.register(modBus);
		modBus.addListener(PlayerDataEvents::registerCapabilities);
		modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) ->
				event.enqueueWork(() -> {
					minefantasy.mfr.archery.ArcheryDispensers.register();
					minefantasy.mfr.bomb.BombDispensers.register();
					minefantasy.mfr.advancement.MFRTriggers.register();
					if (minefantasy.mfr.config.MFRConfig.get(minefantasy.mfr.config.MFRConfig.WEAK_VANILLA_ITEMS))
						minefantasy.mfr.item.WeakVanillaItems.apply();
				}));
		MFRNetwork.register();

	}

	public static ResourceLocation id(String path)
	{
		return new ResourceLocation(MOD_ID, path);
	}
}
