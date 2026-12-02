/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.init;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.blockentity.BellowsBlockEntity;
import minefantasy.mfr.blockentity.BigFurnaceBlockEntity;
import minefantasy.mfr.blockentity.BlastFurnaceBlockEntity;
import minefantasy.mfr.blockentity.BloomeryBlockEntity;
import minefantasy.mfr.blockentity.ChimneyBlockEntity;
import minefantasy.mfr.blockentity.CrucibleBlockEntity;
import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.blockentity.FirepitBlockEntity;
import minefantasy.mfr.blockentity.KitchenBenchBlockEntity;
import minefantasy.mfr.blockentity.RoastBlockEntity;
import minefantasy.mfr.blockentity.ForgeBlockEntity;
import minefantasy.mfr.blockentity.QuernBlockEntity;
import minefantasy.mfr.blockentity.ResearchBenchBlockEntity;
import minefantasy.mfr.blockentity.TanningRackBlockEntity;
import minefantasy.mfr.blockentity.TroughBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Block entity types (1.12.2 tile entities) */
public final class MFRBlockEntities {

	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MineFantasyReforged.MOD_ID);

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<ResearchBenchBlockEntity>> RESEARCH_BENCH = BLOCK_ENTITIES.register("research_bench",
			() -> BlockEntityType.Builder.of(ResearchBenchBlockEntity::new, MFRBlocks.RESEARCH_BENCH.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<ForgeBlockEntity>> FORGE = BLOCK_ENTITIES.register("forge",
			() -> BlockEntityType.Builder.of(ForgeBlockEntity::new, MFRBlocks.FORGE_STONE.get(), MFRBlocks.FORGE_METAL.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<AnvilBlockEntity>> ANVIL = BLOCK_ENTITIES.register("anvil",
			() -> BlockEntityType.Builder.of(AnvilBlockEntity::new, MFRBlocks.ANVIL_STONE.get(), MFRBlocks.ANVIL_BRONZE.get(),
					MFRBlocks.ANVIL_IRON.get(), MFRBlocks.ANVIL_STEEL.get(), MFRBlocks.ANVIL_BLACK_STEEL.get(),
					MFRBlocks.ANVIL_BLUE_STEEL.get(), MFRBlocks.ANVIL_RED_STEEL.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<CarpenterBlockEntity>> CARPENTER = BLOCK_ENTITIES.register("carpenter_bench",
			() -> BlockEntityType.Builder.of(CarpenterBlockEntity::new, MFRBlocks.CARPENTER_BENCH.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<BellowsBlockEntity>> BELLOWS = BLOCK_ENTITIES.register("bellows",
			() -> BlockEntityType.Builder.of(BellowsBlockEntity::new, MFRBlocks.BELLOWS.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<TroughBlockEntity>> TROUGH = BLOCK_ENTITIES.register("trough",
			() -> BlockEntityType.Builder.of(TroughBlockEntity::new, MFRBlocks.TROUGH_WOOD.get()).build(null));
	public static final RegistryObject<BlockEntityType<BloomeryBlockEntity>> BLOOMERY = BLOCK_ENTITIES.register("bloomery",
			() -> BlockEntityType.Builder.of(BloomeryBlockEntity::new, MFRBlocks.BLOOMERY.get()).build(null));
	public static final RegistryObject<BlockEntityType<CrucibleBlockEntity>> CRUCIBLE = BLOCK_ENTITIES.register("crucible",
			() -> BlockEntityType.Builder.of(CrucibleBlockEntity::new, MFRBlocks.CRUCIBLE_STONE.get(), MFRBlocks.CRUCIBLE_FIRECLAY.get(),
					MFRBlocks.CRUCIBLE_AUTO.get(), MFRBlocks.CRUCIBLE_MYTHIC.get(), MFRBlocks.CRUCIBLE_MASTER.get()).build(null));
	public static final RegistryObject<BlockEntityType<ChimneyBlockEntity>> CHIMNEY = BLOCK_ENTITIES.register("chimney",
			() -> BlockEntityType.Builder.of(ChimneyBlockEntity::new, MFRBlocks.CHIMNEY_STONE_THIN.get(), MFRBlocks.CHIMNEY_STONE_WIDE.get(),
					MFRBlocks.CHIMNEY_STONE_EXTRACTOR_WIDE.get(), MFRBlocks.CHIMNEY_PIPE_THIN.get()).build(null));
	public static final RegistryObject<BlockEntityType<BigFurnaceBlockEntity>> BIG_FURNACE = BLOCK_ENTITIES.register("big_furnace",
			() -> BlockEntityType.Builder.of(BigFurnaceBlockEntity::new, MFRBlocks.FURNACE_HEATER.get(), MFRBlocks.FURNACE_STONE.get()).build(null));
	public static final RegistryObject<BlockEntityType<BlastFurnaceBlockEntity>> BLAST_FURNACE = BLOCK_ENTITIES.register("blast_furnace",
			() -> BlockEntityType.Builder.of(BlastFurnaceBlockEntity::new, MFRBlocks.BLAST_CHAMBER.get(), MFRBlocks.BLAST_HEATER.get()).build(null));
	public static final RegistryObject<BlockEntityType<minefantasy.mfr.blockentity.CrossbowBenchBlockEntity>> CROSSBOW_BENCH = BLOCK_ENTITIES.register("crossbow_bench",
			() -> BlockEntityType.Builder.of(minefantasy.mfr.blockentity.CrossbowBenchBlockEntity::new, MFRBlocks.CROSSBOW_BENCH.get()).build(null));
	public static final RegistryObject<BlockEntityType<minefantasy.mfr.blockentity.BombBenchBlockEntity>> BOMB_BENCH = BLOCK_ENTITIES.register("bomb_bench",
			() -> BlockEntityType.Builder.of(minefantasy.mfr.blockentity.BombBenchBlockEntity::new, MFRBlocks.BOMB_BENCH.get()).build(null));
	public static final RegistryObject<BlockEntityType<minefantasy.mfr.blockentity.BombPressBlockEntity>> BOMB_PRESS = BLOCK_ENTITIES.register("bomb_press",
			() -> BlockEntityType.Builder.of(minefantasy.mfr.blockentity.BombPressBlockEntity::new, MFRBlocks.BOMB_PRESS.get()).build(null));
	public static final RegistryObject<BlockEntityType<QuernBlockEntity>> QUERN = BLOCK_ENTITIES.register("quern",
			() -> BlockEntityType.Builder.of(QuernBlockEntity::new, MFRBlocks.QUERN.get()).build(null));
	public static final RegistryObject<BlockEntityType<TanningRackBlockEntity>> TANNING_RACK = BLOCK_ENTITIES.register("tanning_rack",
			() -> BlockEntityType.Builder.of(TanningRackBlockEntity::new, MFRBlocks.TANNER.get(), MFRBlocks.TANNER_REFINED.get(),
					MFRBlocks.TANNER_METAL.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<KitchenBenchBlockEntity>> KITCHEN_BENCH = BLOCK_ENTITIES.register("kitchen_bench",
			() -> BlockEntityType.Builder.of(KitchenBenchBlockEntity::new, MFRBlocks.KITCHEN_BENCH_GRANITE.get(), MFRBlocks.KITCHEN_BENCH_ANDESITE.get(),
					MFRBlocks.KITCHEN_BENCH_DIORITE.get()).build(null));
	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<RoastBlockEntity>> ROAST = BLOCK_ENTITIES.register("roast",
			() -> BlockEntityType.Builder.of(RoastBlockEntity::new, MFRBlocks.STOVE.get(), MFRBlocks.OVEN.get()).build(null));
	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<FirepitBlockEntity>> FIREPIT = BLOCK_ENTITIES.register("firepit",
			() -> BlockEntityType.Builder.of(FirepitBlockEntity::new, MFRBlocks.FIREPIT.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<minefantasy.mfr.storage.RackBlockEntity>> RACK = BLOCK_ENTITIES.register("rack",
			() -> BlockEntityType.Builder.of(minefantasy.mfr.storage.RackBlockEntity::new, MFRBlocks.RACK_WOOD.get()).build(null));
	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<minefantasy.mfr.storage.StorageBoxBlockEntity>> STORAGE_BOX = BLOCK_ENTITIES.register("storage_box",
			() -> BlockEntityType.Builder.of(minefantasy.mfr.storage.StorageBoxBlockEntity::new, MFRBlocks.FOOD_BOX_BASIC.get(),
					MFRBlocks.AMMO_BOX_BASIC.get(), MFRBlocks.CRATE_BASIC.get()).build(null));
	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<minefantasy.mfr.storage.ComponentBlockEntity>> COMPONENT = BLOCK_ENTITIES.register("component",
			() -> BlockEntityType.Builder.of(minefantasy.mfr.storage.ComponentBlockEntity::new, MFRBlocks.COMPONENT.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final RegistryObject<BlockEntityType<minefantasy.mfr.world.structure.WorldGenMarkerBlockEntity>> WORLD_GEN_MARKER = BLOCK_ENTITIES.register("world_gen_marker",
			() -> BlockEntityType.Builder.of(minefantasy.mfr.world.structure.WorldGenMarkerBlockEntity::new, MFRBlocks.WORLD_GEN_MARKER.get()).build(null));

	private MFRBlockEntities() {}
}
