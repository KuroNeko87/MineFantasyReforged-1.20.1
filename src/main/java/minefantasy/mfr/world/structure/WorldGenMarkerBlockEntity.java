/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import minefantasy.mfr.init.MFRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where the next piece of a structure goes (1.12.2 TileEntityWorldGenMarker): after the configured tick rate it puts
 * back the block it replaced and builds its piece there, if the piece fits.
 */
public class WorldGenMarkerBlockEntity extends BlockEntity {

	private String piece = "";
	private String subtype = "normal";
	private int length;
	private int deviation;
	private BlockState previous = Blocks.AIR.defaultBlockState();
	private Direction facing = Direction.NORTH;
	private int ticks;

	/** How far from its marker a piece may build */
	private static final int REACH = 32;

	public WorldGenMarkerBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.WORLD_GEN_MARKER.get(), pos, state);
	}

	public void set(String piece, String subtype, int length, int deviation, BlockState previous, Direction facing, int ticks)
	{
		this.piece = piece;
		this.subtype = subtype;
		this.length = length;
		this.deviation = deviation;
		this.previous = previous;
		this.facing = facing;
		this.ticks = ticks;
		setChanged();
	}

	public static void tick(Level level, BlockPos pos, BlockState state, WorldGenMarkerBlockEntity marker)
	{
		if (marker.ticks++ < StructureConfig.TICK_RATE.get())
			return;
		// a piece reaches up to two chunks out: building into unloaded chunks would load (and generate) them from a
		// block entity tick, or leave half a room. Wait at the edge of the loaded area instead (audit MFR-013)
		if (!level.hasChunksAt(pos.offset(-REACH, 0, -REACH), pos.offset(REACH, 0, REACH)))
		{
			marker.ticks = 0;
			return;
		}
		level.setBlock(pos, marker.previous, 2);
		StructureModule.placeStructure(marker.piece, marker.subtype, marker.length, marker.deviation, level, pos, marker.facing, level.random);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putString("piece", piece);
		tag.putString("sub_type", subtype);
		tag.putInt("length_position", length);
		tag.putInt("deviation", deviation);
		tag.put("previous", NbtUtils.writeBlockState(previous));
		tag.putInt("facing", facing.get3DDataValue());
		tag.putInt("ticks", ticks);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		piece = tag.getString("piece");
		subtype = tag.getString("sub_type");
		length = tag.getInt("length_position");
		deviation = tag.getInt("deviation");
		previous = NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("previous"));
		facing = Direction.from3DDataValue(tag.getInt("facing"));
		ticks = tag.getInt("ticks");
	}
}
