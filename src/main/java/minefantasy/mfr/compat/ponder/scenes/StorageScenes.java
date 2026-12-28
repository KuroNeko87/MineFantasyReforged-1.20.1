/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.init.MFRItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Storage scenes: the tool rack (RackBlock / RackBlockEntity), piles of components set down on the ground
 * (ComponentPlacement / ComponentBlock, the persistent component flag) and storage boxes (StorageBoxBlock).
 */
public final class StorageScenes {

	private StorageScenes() {}

	/** Schematic storage: a wall with a tool rack, a pile of iron bars, a crate */
	public static void storage(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos rack = util.grid().at(1, 2, 2);
		BlockPos pile = util.grid().at(3, 1, 2);
		BlockPos crate = util.grid().at(3, 1, 0);
		scene.title("storage", "Racks, Piles and Boxes");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 1, 1, 1, 2, 1), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(rack), Direction.NORTH);
		scene.idle(15);

		scene.overlay().showControls(util.vector().blockSurface(rack, Direction.SOUTH), Pointing.LEFT, 60).rightClick()
				.withItem(new ItemStack(Items.IRON_SWORD));
		scene.overlay().showText(90)
				.text("A tool rack hangs on a wall. Right-click one of its four hooks with a tool or weapon to hang it, with an empty hand to take it back")
				.pointAt(util.vector().blockSurface(rack, Direction.SOUTH))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
				.text("Long weapons need another rack below them, and polearms one above as well")
				.pointAt(util.vector().blockSurface(rack, Direction.SOUTH))
				.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(pile), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(pile), Pointing.DOWN, 50).rightClick()
				.withItem(MFRItems.BAR.get().create("iron", 1));
		scene.overlay().showText(100)
				.text("Bars, timber, sheets, pots, jugs and huge plates can be set down on top of a solid block as a pile: one at a time, or as many as fit while sneaking")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(pile))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(90)
				.text("A full pile takes another on top. A persistent component flag keeps an emptied pile in place")
				.pointAt(util.vector().topOf(pile))
				.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(crate), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(crate), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(Items.COBBLESTONE, 64));
		scene.overlay().showText(100)
				.text("Boxes hold many stacks of one item: right-click to put the held stack in, with an empty hand to take a stack out. They keep their contents when broken")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(crate))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(90)
				.text("A crate takes anything; a provisions box food, bandages and syringes; an ammunition box arrows, bolts, bombs and mines")
				.pointAt(util.vector().topOf(crate))
				.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}
