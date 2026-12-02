/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A dwarven schematic lying flat (1.12.2 BlockSchematic); as an item it's an artefact to study */
public class SchematicBlock extends Block {

	private static final VoxelShape SHAPE = Block.box(0, 0, 2, 16, 0.5, 13);

	public SchematicBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPE;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return Shapes.empty();
	}
}
