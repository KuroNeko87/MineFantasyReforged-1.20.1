/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.mob.MinotaurEntity;
import minefantasy.mfr.storage.StorageBoxBlockEntity;
import minefantasy.mfr.world.structure.pieces.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A piece of an MFR structure (1.12.2 StructureModuleMFR), built straight into the world relative to its origin and
 * facing. Big structures grow piece by piece: a piece leaves a marker (WorldGenMarkerBlock) where the next one goes,
 * and the marker builds it a tick later, if there's room. Pieces are named, not looked up by class as in 1.12.2.
 */
public abstract class StructureModule {

	public interface Factory {
		StructureModule create(Level level, BlockPos pos, Direction facing, RandomSource random);
	}

	private static final Map<String, Factory> PIECES = new HashMap<>();

	static
	{
		PIECES.put("ancient_forge_entry", StructureGenAncientForgeEntry::new);
		PIECES.put("ancient_altar", StructureGenAncientAltar::new);
		PIECES.put("ds_entry", (level, pos, facing, random) -> new StructureGenDSEntry(level, pos, facing, random, false));
		PIECES.put("ds_entry_surface", (level, pos, facing, random) -> new StructureGenDSEntry(level, pos, facing, random, true));
		PIECES.put("ds_stairs", StructureGenDSStairs::new);
		PIECES.put("ds_hall", StructureGenDSHall::new);
		PIECES.put("ds_intersection", StructureGenDSIntersection::new);
		PIECES.put("ds_crossroads", StructureGenDSCrossroads::new);
		PIECES.put("ds_room", StructureGenDSRoom::new);
		PIECES.put("ds_room_sml", StructureGenDSRoomSml::new);
		PIECES.put("ds_room_sml2", StructureGenDSRoomSml2::new);
		PIECES.put("ds_surface_appendage", StructureGenDSSurfaceAppendage::new);
	}

	public final Level world;
	public final BlockPos pos;
	public final Direction facing;
	public final RandomSource random;
	public int lengthId;
	public int deviationCount;
	protected String subtype = "normal";

	protected StructureModule(Level world, BlockPos pos, Direction facing, RandomSource random)
	{
		this.world = world;
		this.pos = pos;
		this.facing = facing;
		this.random = random;
	}

	/** Builds the named piece if it fits (1.12.2 placeStructure) */
	public static void placeStructure(String id, String subtype, int lengthId, int deviation, Level level, BlockPos pos, Direction facing,
			RandomSource random)
	{
		Factory factory = PIECES.get(id);
		if (factory == null)
		{
			MineFantasyReforged.LOG.warn("Unknown structure piece {} at {}", id, pos);
			return;
		}
		StructureModule module = factory.create(level, pos, facing, random);
		module.subtype = subtype;
		module.lengthId = lengthId;
		module.deviationCount = deviation;
		if (module.canGenerate())
			module.generate();
	}

	public abstract void generate();

	public boolean canGenerate()
	{
		return true;
	}

	// ------------------------------------------------------------------ placing blocks

	public void placeBlock(Level world, Block block, int x, int y, int z)
	{
		placeBlock(world, block, x, y, z, facing);
	}

	public void placeBlock(Level world, Block block, int x, int y, int z, Direction facing)
	{
		world.setBlock(offsetPos(x, y, z, facing), block.defaultBlockState(), 2);
	}

	public void placeBlockWithState(Level world, BlockState state, int x, int y, int z)
	{
		placeBlockWithState(world, state, x, y, z, facing);
	}

	public void placeBlockWithState(Level world, BlockState state, int x, int y, int z, Direction facing)
	{
		world.setBlock(offsetPos(x, y, z, facing), state, 2);
	}

	public void placeStairBlock(Level world, Block block, int x, int y, int z, Direction offsetFacing, Direction stairFacing)
	{
		world.setBlock(offsetPos(x, y, z, offsetFacing), block.defaultBlockState().setValue(StairBlock.FACING, stairFacing), 2);
	}

	/** Stone bricks go mossy, chiselled or cracked, reinforced bricks mossy or cracked, engravings vary */
	public BlockState getRandomVariantBlock(Block block, RandomSource random)
	{
		float f = random.nextFloat();
		if (block == Blocks.STONE_BRICKS)
		{
			if (f < 0.2F)
				return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
			if (f < 0.5F)
				return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
			if (f < 0.55F)
				return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
			return Blocks.STONE_BRICKS.defaultBlockState();
		}
		if (block == MFRBlocks.REINFORCED_STONE_BRICKS.get())
		{
			if (f < 0.2F)
				return MFRBlocks.REINFORCED_STONE_BRICKS_MOSSY.get().defaultBlockState();
			if (f < 0.55F)
				return MFRBlocks.REINFORCED_STONE_BRICKS_CRACKED.get().defaultBlockState();
			return MFRBlocks.REINFORCED_STONE_BRICKS.get().defaultBlockState();
		}
		if (block == MFRBlocks.REINFORCED_STONE_ENGRAVED_1.get())
		{
			if (f < 0.2F)
				return MFRBlocks.REINFORCED_STONE_ENGRAVED_1.get().defaultBlockState();
			if (f < 0.5F)
				return MFRBlocks.REINFORCED_STONE_ENGRAVED_2.get().defaultBlockState();
			if (f < 0.55F)
				return MFRBlocks.REINFORCED_STONE_ENGRAVED_3.get().defaultBlockState();
			return MFRBlocks.REINFORCED_STONE_ENGRAVED_1.get().defaultBlockState();
		}
		return Blocks.AIR.defaultBlockState();
	}

	public void placeSpawner(Level world, int x, int y, int z, EntityType<?> mob)
	{
		placeBlock(world, Blocks.SPAWNER, x, y, z);
		if (world.getBlockEntity(offsetPos(x, y, z, facing)) instanceof SpawnerBlockEntity spawner)
			spawner.setEntityId(mob, random);
		else
			placeBlock(world, Blocks.AIR, x, y, z);
	}

	/** A chest at x, y, z facing chestFacing (null: its default), filled from the loot table when first opened */
	@Nullable
	protected ChestBlockEntity placeChest(int x, int y, int z, @Nullable Direction chestFacing, ResourceLocation loot)
	{
		BlockState chest = Blocks.CHEST.defaultBlockState();
		if (chestFacing != null)
			chest = chest.setValue(ChestBlock.FACING, chestFacing);
		placeBlockWithState(world, chest, x, y, z);
		if (world.getBlockEntity(offsetPos(x, y, z, facing)) instanceof ChestBlockEntity entity)
		{
			entity.setLootTable(loot, random.nextLong());
			return entity;
		}
		return null;
	}

	/** An ammunition box of refined wood, stocked with a stack or two of one thing from the loot table (1.12.2 placeAmmoBox) */
	protected void placeAmmoBox(int x, int y, int z, Direction boxFacing, ResourceLocation loot)
	{
		placeBlockWithState(world, MFRBlocks.AMMO_BOX_BASIC.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, boxFacing), x, y, z);
		if (!(world instanceof ServerLevel server) || !(world.getBlockEntity(offsetPos(x, y, z, facing)) instanceof StorageBoxBlockEntity box))
			return;
		List<ItemStack> result = server.getServer().getLootData().getLootTable(loot)
				.getRandomItems(new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(box.getBlockPos()))
						.create(LootContextParamSets.CHEST));
		if (result.isEmpty())
			return;
		ItemStack ammo = result.get(random.nextInt(result.size()));
		int stock = ammo.getMaxStackSize() * (random.nextInt(2) + 1) + (ammo.getCount() > 1 ? random.nextInt(ammo.getCount()) : 0);
		if (ammo.getItem() instanceof minefantasy.mfr.bomb.BombItem || ammo.getItem() instanceof minefantasy.mfr.bomb.MineItem)
			stock = Math.max(1, stock / 4);
		box.setMaterial(minefantasy.mfr.material.CustomMaterialRegistry.getMaterial("refined_wood"));
		box.setContents(ammo, stock);
	}

	/** A minotaur of the place's kind and this rank, guarding its spot (1.12.2 new EntityMinotaur + worldGenTier) */
	protected void placeMinotaur(int x, int y, int z, int tier)
	{
		MinotaurEntity mob = MFREntities.MINOTAUR.get().create(world);
		if (mob == null)
			return;
		BlockPos at = offsetPos(x, y, z, facing);
		mob.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, Mth.wrapDegrees(random.nextFloat() * 360F), 0F);
		mob.worldGenTier(speciesOf(subtype), tier);
		mob.setPersistenceRequired();
		world.addFreshEntity(mob);
	}

	/** "frost" pieces have frost minotaurs, "nether" ones dread minotaurs (1.12.2 MinotaurBreed.getEnvironment(String)) */
	protected static int speciesOf(String subtype)
	{
		return subtype.equalsIgnoreCase("frost") ? 2 : subtype.equalsIgnoreCase("nether") ? 1 : 0;
	}

	public boolean isUnbreakable(Level world, int x, int y, int z, Direction facing)
	{
		return getHardness(world, x, y, z, facing) < 0;
	}

	public float getHardness(Level world, int x, int y, int z, Direction facing)
	{
		BlockPos at = offsetPos(x, y, z, facing);
		return world.getBlockState(at).getDestroySpeed(world, at);
	}

	/** x is across, z is forward: north builds toward +z, east toward -x, south toward -z, west toward +x (1.12.2's layout) */
	public BlockPos offsetPos(int xo, int yo, int zo, Direction facing)
	{
		return offset(pos, xo, yo, zo, facing);
	}

	public static BlockPos offset(BlockPos pos, int xo, int yo, int zo, Direction facing)
	{
		int x = pos.getX();
		int y = pos.getY() + yo;
		int z = pos.getZ();
		switch (facing)
		{
			case EAST ->
			{
				x -= zo;
				z += xo;
			}
			case SOUTH ->
			{
				x -= xo;
				z -= zo;
			}
			case WEST ->
			{
				x += zo;
				z -= xo;
			}
			default ->
			{
				x += xo;
				z += zo;
			}
		}
		return new BlockPos(x, y, z);
	}

	/** A column of the block down to the ground, through up to `penetration` blocks of soil (1.12.2 buildFoundation) */
	protected void buildFoundation(BlockState state, int x, int y, int z, int max, int penetration, boolean relative)
	{
		penetration -= y;
		int initPenetration = penetration;
		while (-y < max)
		{
			BlockState current = world.getBlockState(offsetPos(x, y, z, facing));
			boolean empty = current.canBeReplaced();
			if (isUnbreakable(world, x, y, z, facing) || world.isOutsideBuildHeight(offsetPos(x, y, z, facing)))
				return;
			if (!empty)
				--penetration;
			else if (!relative)
				penetration = initPenetration;
			if (empty || penetration >= 0)
			{
				placeBlockWithState(world, state, x, y, z);
				--y;
			}
			else
				return;
		}
	}

	protected void mapStructure(int x, int y, int z, String piece)
	{
		mapStructure(x, y, z, facing, piece);
	}

	protected void mapStructure(int x, int y, int z, Direction facing, String piece)
	{
		mapStructure(x, y, z, facing, piece, 0);
	}

	/** Leaves a marker for the next piece, built after `delay` more ticks */
	protected void mapStructure(int x, int y, int z, Direction facing, String piece, int delay)
	{
		BlockPos at = offsetPos(x, y, z, this.facing);
		if (world.isOutsideBuildHeight(at))
			return;
		BlockState previous = world.getBlockState(at);
		world.setBlock(at, MFRBlocks.WORLD_GEN_MARKER.get().defaultBlockState(), 2);
		BlockEntity entity = world.getBlockEntity(at);
		if (entity instanceof WorldGenMarkerBlockEntity marker)
			marker.set(piece, subtype, lengthId - 1, deviationCount, previous, facing, -delay);
	}

	// ------------------------------------------------------------------ helpers for converted 1.12.2 code

	protected static BlockState state(Block block)
	{
		return block.defaultBlockState();
	}

	/** The reinforced stone a stronghold won't build over (its own walls) */
	protected static boolean allowBuildOverBlock(BlockState state)
	{
		Block block = state.getBlock();
		return block != MFRBlocks.REINFORCED_STONE_BRICKS.get() && block != MFRBlocks.REINFORCED_STONE.get()
				&& block != MFRBlocks.REINFORCED_STONE_ENGRAVED_0.get() && block != MFRBlocks.REINFORCED_STONE_ENGRAVED_1.get()
				&& block != MFRBlocks.REINFORCED_STONE_ENGRAVED_2.get() && block != MFRBlocks.REINFORCED_STONE_ENGRAVED_3.get();
	}

	/** A stronghold piece fits where its box is mostly solid rock and none of it is stronghold or bedrock */
	protected boolean fitsUnderground(int widthSpan, int depth, int height, boolean descending, float maxAir)
	{
		int filled = 0, empty = 0;
		for (int x = -widthSpan; x <= widthSpan; x++)
			for (int y = 0; y <= height; y++)
				for (int z = 1; z <= depth; z++)
				{
					int yy = descending ? y - z : y;
					BlockState state = world.getBlockState(offsetPos(x, yy, z, facing));
					if (!allowBuildOverBlock(state) || isUnbreakable(world, x, yy, z, facing))
						return false;
					if (!state.isSolid())
						++empty;
					else
						++filled;
				}
		return (float) empty / (float) (empty + filled) < maxAir;
	}
}
