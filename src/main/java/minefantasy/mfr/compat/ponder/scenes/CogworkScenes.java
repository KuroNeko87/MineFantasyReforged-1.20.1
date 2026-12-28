/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.cogwork.CogworkEntity;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.material.MaterialHelper;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * The cogwork suit (FrameBlock, FrameHolderBlock, CogworkBlock, CogworkEntity): a frame holder made from a frame
 * with three frames beside it, a spanner and a cogwork pulley; legs, chest and helmet stacked under it and built
 * into a suit with a spanner; refined fuel; plating bolted on under the holder.
 */
public final class CogworkScenes {

	private CogworkScenes() {}

	/** Schematic cogwork: legs, chest and helmet blocks under a frame holder on a frame gantry */
	public static void cogwork(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos holder = util.grid().at(2, 4, 2);
		BlockPos chest = util.grid().at(2, 2, 2);
		ItemStack spanner = MaterialHelper.construct(MFRItems.STANDARD_SPANNER.get(), "iron");
		scene.title("cogwork", "Building a Cogwork Suit");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 1, 1, 3, 4, 3).substract(util.select().fromTo(2, 1, 2, 2, 3, 2)), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showControls(util.vector().topOf(holder), Pointing.DOWN, 60).rightClick().withItem(spanner);
		scene.overlay().showText(100)
				.text("A cogwork suit is built under a frame holder. Hit a frame with exactly three frames beside it with a spanner, a cogwork pulley in your inventory, to make one")
				.pointAt(util.vector().topOf(holder))
				.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 3, 2), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
				.text("Stack the cogwork legs, chest and helmet under it, the helmet just below the holder")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(chest, Direction.WEST))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(chest, Direction.WEST), Pointing.RIGHT, 50).rightClick().withItem(spanner);
		scene.idle(20);
		scene.world().setBlock(util.grid().at(2, 1, 2), Blocks.AIR.defaultBlockState(), true);
		scene.world().setBlock(chest, Blocks.AIR.defaultBlockState(), true);
		scene.world().setBlock(util.grid().at(2, 3, 2), Blocks.AIR.defaultBlockState(), true);
		// the suit itself, where CogworkBlock.tryBuild puts it: standing on the floor under the holder
		scene.world().createEntity(level -> {
			CogworkEntity suit = new CogworkEntity(level);
			suit.moveTo(chest.getX() + 0.5D, chest.getY() - 0.95D, chest.getZ() + 0.5D, 180F, 0F);
			suit.setYHeadRot(180F);
			suit.setYBodyRot(180F);
			return suit;
		});
		scene.overlay().showText(80)
				.text("Hit the chest with a spanner, and the three blocks become a suit")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(chest, Direction.WEST))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().centerOf(chest), Pointing.RIGHT, 50).rightClick()
				.withItem(new ItemStack(MFRItems.COKE.get()));
		scene.overlay().showText(90)
				.text("Give it refined fuel, such as coke, by right-clicking it; then right-click to climb in. It burns fuel by its weight, faster when running")
				.attachKeyFrame()
				.pointAt(util.vector().centerOf(chest))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().centerOf(chest), Pointing.RIGHT, 50).rightClick()
				.withItem(new ItemStack(MFRItems.BOLT.get()));
		scene.overlay().showText(100)
				.text("A bare frame stops little. Under the holder, right-click it with cogwork plating, with bolts in your inventory, until all sixteen are in and the plating goes on")
				.attachKeyFrame()
				.pointAt(util.vector().centerOf(chest))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(80)
				.text("A spanner takes the plating off again, under the holder, keeping its wear")
				.pointAt(util.vector().centerOf(chest))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}
}
