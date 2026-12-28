/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.block.BigFurnaceBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Furnace and smoke scenes. The big furnace (BigFurnaceBlock / BigFurnaceBlockEntity): a heater burning forge fuel
 * under a furnace that smelts four items at once, both walled in at the sides and back, the front open, firebrick on
 * top, bellows on the heater. Chimneys (ChimneyBlock / ChimneyBlockEntity / ChimneyPipeBlock, Smoke): indoor smoke,
 * extractor chimneys beside or above the source, capacities, pipes, venting at the top.
 */
public final class FurnaceScenes {

	private FurnaceScenes() {}

	/** Schematic big_furnace: heater and furnace in firebrick, front (south) open */
	public static void bigFurnace(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos heater = util.grid().at(2, 1, 2);
		BlockPos furnace = util.grid().at(2, 2, 2);
		scene.title("big_furnace", "The Big Furnace");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 1, 1, 3, 1, 3), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
				.text("The furnace heater burns forge fuel, such as coal. Right-click it to open it and put the fuel in")
				.pointAt(util.vector().blockSurface(heater, Direction.SOUTH))
				.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(1, 2, 1, 3, 3, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
				.text("The furnace on top takes the heater's heat and smelts four items at once. It does not cook food")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(furnace, Direction.SOUTH))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showOutlineWithText(util.select().fromTo(1, 1, 1, 3, 3, 3), 100)
				.text("Both must be built in: solid blocks at the sides and back, either firebrick or more of the same block, the front left open, and firebrick on top of the furnace")
				.attachKeyFrame()
				.colored(PonderPalette.GREEN)
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(util.vector().blockSurface(heater, Direction.SOUTH), Pointing.UP, 50).rightClick()
				.withItem(new ItemStack(Items.COAL));
		scene.idle(10);
		scene.world().modifyBlock(heater, s -> s.setValue(BigFurnaceBlock.BURNING, true), false);
		scene.world().modifyBlock(furnace, s -> s.setValue(BigFurnaceBlock.BURNING, true), false);
		scene.overlay().showText(80)
				.text("Bellows pointing at the heater push its heat up to one and a half times the fuel's")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(heater, Direction.SOUTH))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Schematic chimneys: a lit forge, an extractor beside it, two wide chimneys above, a pipe from the side */
	public static void chimneys(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos forge = util.grid().at(1, 1, 2);
		BlockPos extractor = util.grid().at(2, 1, 2);
		BlockPos top = util.grid().at(2, 3, 2);
		scene.title("chimneys", "Smoke and Chimneys");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(forge), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(90)
				.text("Hot forges, crucibles and bloomeries smoke when they burn indoors. Without a way out the smoke fills the room as clouds that make people sick")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(extractor), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
				.text("An extractor chimney next to the source, or just above it, draws the smoke in")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(extractor))
				.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(2, 2, 2, 2, 3, 2), Direction.DOWN);
		scene.idle(15);
		scene.effects().emitParticles(util.vector().topOf(top), scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, util.vector().of(0, 0.05, 0)), 2, 40);
		scene.overlay().showText(100)
				.text("Chimneys pass smoke upward and let it out of the top, so build them up through the roof. A thin chimney holds 5 smoke, a wide one 10, an extractor 15")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(top))
				.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(3, 2, 2, 4, 2, 2), Direction.WEST);
		scene.idle(15);
		scene.overlay().showText(90)
				.text("Smoke pipes join any chimney or pipe around them. Wide chimneys take smoke in from pipes at their sides")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(4, 2, 2))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
				.text("A chimney that is overfull and cannot vent may blow up")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(top))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}
}
