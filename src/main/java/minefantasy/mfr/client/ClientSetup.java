/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.TroughBlockEntity;
import minefantasy.mfr.client.bench.AnvilRenderer;
import minefantasy.mfr.client.bench.AnvilScreen;
import minefantasy.mfr.client.bench.BellowsRenderer;
import minefantasy.mfr.client.bench.BigFurnaceRenderer;
import minefantasy.mfr.client.bench.BigFurnaceScreen;
import minefantasy.mfr.client.bench.BlastFurnaceScreen;
import minefantasy.mfr.client.bench.BloomeryScreen;
import minefantasy.mfr.client.bench.CarpenterScreen;
import minefantasy.mfr.menu.CarpenterMenu;
import minefantasy.mfr.client.bench.CrucibleScreen;
import minefantasy.mfr.client.bench.QuernRenderer;
import minefantasy.mfr.client.bench.QuernScreen;
import minefantasy.mfr.client.bench.TanningRackRenderer;
import minefantasy.mfr.client.bench.ForgeRenderer;
import minefantasy.mfr.client.bench.ForgeScreen;
import minefantasy.mfr.client.bench.HotItemModel;
import minefantasy.mfr.client.bench.TroughRenderer;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.init.MFRMenus;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.item.TroughItem;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.armour.MFRArmourItem;
import minefantasy.mfr.client.food.KitchenBenchRenderer;
import minefantasy.mfr.client.food.KitchenBenchScreen;
import minefantasy.mfr.client.food.RoastRenderer;
import minefantasy.mfr.food.MultiFoodItem;
import minefantasy.mfr.tool.ForgedToolItem;
import minefantasy.mfr.weapon.WeaponItem;
import minefantasy.mfr.tool.CrafterToolItem;
import minefantasy.mfr.tool.ShearsToolItem;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.item.ItemProperties;
import minefantasy.mfr.archery.MFRBowItem;
import minefantasy.mfr.client.archery.MFRArrowRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/** Screens, block entity renderers and colour handlers (1.12.2 ClientProxy, ItemColorsMFR, BlockColorsMFR) */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {

	private static final int WHITE = 0xFFFFFF;

	private ClientSetup() {}

	private static List<RegistryObject<Block>> leaves()
	{
		return List.of(MFRBlocks.YEW_LEAVES, MFRBlocks.IRONBARK_LEAVES, MFRBlocks.EBONY_LEAVES);
	}

	@SubscribeEvent
	public static void clientSetup(FMLClientSetupEvent event)
	{
		// Ponder scenes: registered from client setup, as Ponder expects; only when installed and switched on
		if (minefantasy.mfr.compat.common.Compat.Mod.PONDER.isActive())
			minefantasy.mfr.compat.ponder.MFRPonder.register();
		event.enqueueWork(() -> {
			MenuScreens.register(MFRMenus.RESEARCH_BENCH.get(), ResearchBenchScreen::new);
			MenuScreens.register(MFRMenus.FORGE.get(), ForgeScreen::new);
			MenuScreens.register(MFRMenus.ANVIL.get(), AnvilScreen::new);
			MenuScreens.register(MFRMenus.CARPENTER.get(), CarpenterScreen<CarpenterMenu>::new);
			MenuScreens.register(MFRMenus.BLOOMERY.get(), BloomeryScreen::new);
			MenuScreens.register(MFRMenus.CRUCIBLE.get(), CrucibleScreen::new);
			MenuScreens.register(MFRMenus.BIG_FURNACE.get(), BigFurnaceScreen::new);
			MenuScreens.register(MFRMenus.BLAST_FURNACE.get(), BlastFurnaceScreen::new);
			MenuScreens.register(MFRMenus.QUERN.get(), QuernScreen::new);
			MenuScreens.register(MFRMenus.KITCHEN_BENCH.get(), KitchenBenchScreen::new);
			MenuScreens.register(MFRMenus.CROSSBOW_BENCH.get(), minefantasy.mfr.client.bench.CrossbowBenchScreen::new);
			MenuScreens.register(MFRMenus.BOMB_BENCH.get(), minefantasy.mfr.client.bench.BombBenchScreen::new);
			ItemProperties.register(MFRItems.SPYGLASS.get(), MineFantasyReforged.id("mode"), (stack, level, entity, seed) ->
					minefantasy.mfr.gadget.SpyglassItem.getMode(stack));
			// Bombs and mines pick their picture by casing and filling (1.12.2 property overrides)
			for (Item explosive : new Item[] {MFRItems.BOMB_CUSTOM.get(), MFRItems.MINE_CUSTOM.get()})
			{
				ItemProperties.register(explosive, MineFantasyReforged.id("casing"), (stack, level, entity, seed) ->
						((minefantasy.mfr.bomb.ExplosiveItem) stack.getItem()).getExplosive(stack).casing().ordinal());
				ItemProperties.register(explosive, MineFantasyReforged.id("filling"), (stack, level, entity, seed) ->
						((minefantasy.mfr.bomb.ExplosiveItem) stack.getItem()).getExplosive(stack).filling().ordinal() + 1);
			}
			// MFR bows draw over their own time (1.12.2 pull / pulling, under the mod's namespace)
			for (RegistryObject<Item> object : MFRItems.ITEMS.getEntries())
				if (object.get() instanceof MFRBowItem bow)
				{
					ItemProperties.register(bow, MineFantasyReforged.id("pull"), (stack, level, entity, seed) ->
							entity == null || entity.getUseItem() != stack ? 0F : bow.getPull(stack, entity));
					ItemProperties.register(bow, MineFantasyReforged.id("pulling"), (stack, level, entity, seed) ->
							entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1F : 0F);
				}
			// wet and dry wash cloths
			ItemProperties.register(MFRItems.WASH_CLOTH_WOOL.get(), MineFantasyReforged.id("uses"),
					(stack, level, entity, seed) -> stack.getDamageValue());
			// sweetrolls, sandwiches and eclairs show how much is left
			for (RegistryObject<Item> object : MFRItems.ITEMS.getEntries())
				if (object.get() instanceof MultiFoodItem)
					ItemProperties.register(object.get(), MineFantasyReforged.id(MultiFoodItem.BITES),
							(stack, level, entity, seed) -> MultiFoodItem.getBites(stack));
		});
		// The block models carry render_type already; this fallback is for connected-texture mods (Athena)
		// whose replacement models don't report a render type of their own.
		for (RegistryObject<Block> glass : List.of(MFRBlocks.WINDOW, MFRBlocks.FRAMED_GLASS, MFRBlocks.WINDOW_PANE, MFRBlocks.FRAMED_GLASS_PANE))
		{
			ItemBlockRenderTypes.setRenderLayer(glass.get(), RenderType.cutout());
		}
	}

	@SubscribeEvent
	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
	{
		event.registerBlockEntityRenderer(MFRBlockEntities.FORGE.get(), ForgeRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.ANVIL.get(), AnvilRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.BELLOWS.get(), BellowsRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.TROUGH.get(), TroughRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.RACK.get(), minefantasy.mfr.client.storage.RackRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.STORAGE_BOX.get(), minefantasy.mfr.client.storage.StorageBoxRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.COMPONENT.get(), minefantasy.mfr.client.storage.ComponentRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.BIG_FURNACE.get(), BigFurnaceRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.QUERN.get(), QuernRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.TANNING_RACK.get(), TanningRackRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.ROAST.get(), RoastRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.KITCHEN_BENCH.get(), KitchenBenchRenderer::new);
		event.registerBlockEntityRenderer(MFRBlockEntities.BOMB_PRESS.get(), minefantasy.mfr.client.bench.BombPressRenderer::new);
		// smoke is only its particles, spawned client side in SmokeEntity.tick
		event.registerEntityRenderer(MFREntities.SMOKE.get(), NoopRenderer::new);
		event.registerEntityRenderer(MFREntities.ARROW.get(), MFRArrowRenderer::new);
		event.registerEntityRenderer(MFREntities.BOMB.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
		event.registerEntityRenderer(MFREntities.MINE.get(), minefantasy.mfr.client.bomb.MineRenderer::new);
		event.registerEntityRenderer(MFREntities.PARACHUTE.get(), minefantasy.mfr.client.gadget.ParachuteRenderer::new);
		event.registerEntityRenderer(MFREntities.COGWORK.get(), minefantasy.mfr.client.cogwork.CogworkRenderer::new);
		event.registerEntityRenderer(MFREntities.DRAGON.get(), minefantasy.mfr.client.mob.DragonRenderer::new);
		event.registerEntityRenderer(MFREntities.DRAGON_BREATH.get(), minefantasy.mfr.client.mob.DragonBreathRenderer::new);
		event.registerEntityRenderer(MFREntities.MINOTAUR.get(), minefantasy.mfr.client.mob.MobRenderers.Minotaur::new);
		event.registerEntityRenderer(MFREntities.HOUND.get(), minefantasy.mfr.client.mob.MobRenderers.Hound::new);
	}

	@SubscribeEvent
	public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event)
	{
		event.registerLayerDefinition(BellowsRenderer.LAYER, BellowsRenderer::createLayer);
		event.registerLayerDefinition(minefantasy.mfr.client.bench.BombPressRenderer.LAYER, minefantasy.mfr.client.bench.BombPressRenderer::createLayer);
		event.registerLayerDefinition(minefantasy.mfr.client.gadget.ParachuteRenderer.LAYER, minefantasy.mfr.client.gadget.ParachuteRenderer::createLayer);
		event.registerLayerDefinition(TanningRackRenderer.METAL_LAYER, TanningRackRenderer::createMetalLayer);
		event.registerLayerDefinition(minefantasy.mfr.client.cogwork.CogworkModel.LAYER, minefantasy.mfr.client.cogwork.CogworkModel::createLayer);
		for (minefantasy.mfr.client.mob.DragonModel.Kind kind : minefantasy.mfr.client.mob.DragonModel.Kind.values())
			event.registerLayerDefinition(kind.layer, kind.definition);
		event.registerLayerDefinition(minefantasy.mfr.client.mob.MinotaurModel.LAYER, minefantasy.mfr.client.mob.MinotaurModel::createBodyLayer);
		event.registerLayerDefinition(minefantasy.mfr.client.mob.HoundModel.LAYER, minefantasy.mfr.client.mob.HoundModel::createBodyLayer);
		event.registerLayerDefinition(BigFurnaceRenderer.LAYER, BigFurnaceRenderer::createLayer);
		event.registerLayerDefinition(QuernRenderer.LAYER, QuernRenderer::createLayer);
		// storage (M6c)
		var boxes = minefantasy.mfr.client.storage.StorageBoxRenderer.LAYERS;
		event.registerLayerDefinition(boxes.get(minefantasy.mfr.storage.StorageBoxBlock.Type.FOOD), minefantasy.mfr.client.storage.StorageBoxRenderer::createFoodLayer);
		event.registerLayerDefinition(boxes.get(minefantasy.mfr.storage.StorageBoxBlock.Type.AMMO), minefantasy.mfr.client.storage.StorageBoxRenderer::createAmmoLayer);
		event.registerLayerDefinition(boxes.get(minefantasy.mfr.storage.StorageBoxBlock.Type.CRATE), minefantasy.mfr.client.storage.StorageBoxRenderer::createCrateLayer);
		minefantasy.mfr.client.storage.ComponentRenderer.layerDefinitions().forEach((shape, layer) ->
				event.registerLayerDefinition(minefantasy.mfr.client.storage.ComponentRenderer.LAYERS.get(shape), layer));
	}

	@SubscribeEvent
	public static void blockColors(RegisterColorHandlersEvent.Block event)
	{
		for (RegistryObject<Block> leaves : leaves())
			event.register((state, level, pos, tint) -> level != null && pos != null
					? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor(), leaves.get());
		event.register((state, level, pos, tint) -> level != null && pos != null
				? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor(), MFRBlocks.BERRY_BUSH.get());
		// Troughs take the colour of their wood
		event.register((state, level, pos, tint) -> level != null && pos != null && level.getBlockEntity(pos) instanceof TroughBlockEntity trough
				? trough.getMaterial().getColour() : CustomMaterialRegistry.getMaterial("scrap_wood").getColour(), MFRBlocks.TROUGH_WOOD.get());
		// Tool racks too (M6c)
		event.register((state, level, pos, tint) -> level != null && pos != null && level.getBlockEntity(pos) instanceof minefantasy.mfr.storage.WoodDecorBlockEntity decor
				? decor.getMaterial().getColour() : CustomMaterialRegistry.getMaterial("scrap_wood").getColour(), MFRBlocks.RACK_WOOD.get());
	}

	@SubscribeEvent
	public static void itemColors(RegisterColorHandlersEvent.Item event)
	{
		for (RegistryObject<Block> leaves : leaves())
			event.register((stack, tint) -> FoliageColor.getDefaultColor(), leaves.get());
		event.register((stack, tint) -> FoliageColor.getDefaultColor(), MFRBlocks.BERRY_BUSH.get());

		event.register(HotItemModel::getColour, MFRItems.HOT_ITEM.get());
		// The syringe's fill takes the potion's colour
		event.register((stack, tint) -> tint == 1 ? net.minecraft.world.item.alchemy.PotionUtils.getColor(stack) : WHITE, MFRItems.SYRINGE.get());

		for (RegistryObject<Item> object : MFRItems.ITEMS.getEntries())
		{
			Item item = object.get();
			if (item instanceof MFRArmourItem armour)
				// Layer 0 is the metal (or dye), layer 1 the detail
				event.register(armour::getIconColour, item);
			else if (item instanceof CrafterToolItem tool)
			{
				// Layer 0 is the head (main material), layer 1 the haft when the tool has one, the rest is detail
				if (tool.isCustom())
					event.register((stack, tint) -> tint == 0 ? MaterialHelper.getColour(stack, 0)
							: tint == 1 && tool.hasHaft() ? MaterialHelper.getColour(stack, 1) : WHITE, item);
			}
			else if (item instanceof WeaponItem || item instanceof ForgedToolItem)
			{
				// Forged weapons and tools: layer 0 the head, layer 1 the haft, layer 2 detail; stone and training ones untinted
				if (((IMaterialItem) item).getMaterialType() != CustomMaterialType.NONE)
					event.register((stack, tint) -> tint == 0 || tint == 1 ? MaterialHelper.getColour(stack, tint) : WHITE, item);
			}
			else if (item instanceof ShearsToolItem || item instanceof TroughItem || item instanceof minefantasy.mfr.storage.WoodDecorItem)
				event.register((stack, tint) -> tint == 0 ? MaterialHelper.getColour(stack, 0) : WHITE, item);
			else if (item instanceof IMaterialItem materialItem && materialItem.getMaterialType() != CustomMaterialType.NONE)
				// Material components: layer 0 is the main material, layer 1 the haft
				event.register((stack, tint) -> tint == 0 || tint == 1 ? MaterialHelper.getColour(stack, tint) : WHITE, item);
		}
	}
}
