/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.block.ForgeBlock;
import minefantasy.mfr.init.MFRItems;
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
 * Heating scenes. Each step shows only what the blocks really do (ForgeBlock / ForgeBlockEntity, BellowsBlock /
 * BellowsBlockEntity): fuel by right click, lighting with a flame (stone forge) or redstone (advanced forge), the
 * blockstate heat steps 1-3 that follow the temperature, heatable items put in by right click and taken out hot with
 * tongs, burns without blacksmith attire, bellows raising the heat.
 */
public final class HeatingScenes {

	private HeatingScenes() {}

	/** Schematic forge_heating: a stone forge in the middle of a 5x5 plate */
	public static void forgeHeating(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos forge = util.grid().at(2, 1, 2);
		scene.title("forge_heating", "Heating Metal in a Forge");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(forge), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(70)
				.text("A forge heats metal until it is hot enough to work at the anvil")
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(Items.COAL));
		scene.overlay().showText(70)
				.text("Right-click it with fuel such as coal or charcoal. Each fuel burns for a while at its own temperature")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(forge, Direction.WEST))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(Items.FLINT_AND_STEEL));
		scene.overlay().showText(70)
				.text("Light the fuelled forge with flint and steel or a tinderbox")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(forge, Direction.WEST))
				.placeNearTarget();
		scene.idle(20);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.LIT, true).setValue(ForgeBlock.HEAT, 1), false);
		scene.idle(60);

		scene.overlay().showText(80)
				.text("The fire climbs slowly toward the fuel's temperature, and the flames grow with it")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(30);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.HEAT, 2), false);
		scene.idle(30);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.HEAT, 3), false);
		scene.idle(30);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick()
				.withItem(MFRItems.BAR.get().create("iron", 1));
		scene.overlay().showText(80)
				.text("Right-click with a metal bar or hunk to put it in. It heats while the forge burns, and cools when the fire is out")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_TONGS.get()));
		scene.overlay().showText(90)
				.text("Take the hot metal out by using tongs on the top of the forge. Using a lit forge without Blacksmith Attire sets you on fire")
				.attachKeyFrame()
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	/** Schematic forge_metal: an advanced forge with a floor lever east of it */
	public static void forgeMetal(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos forge = util.grid().at(2, 1, 2);
		BlockPos lever = util.grid().at(3, 1, 2);
		scene.title("forge_metal", "The Advanced Forge");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(forge), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
				.text("The advanced forge heats metal like the stone forge, holds twice as much fuel and is lit by redstone instead of a flame")
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(Items.COAL));
		scene.overlay().showText(70)
				.text("Fuel goes in by right-click, or from a hopper above it")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(forge, Direction.WEST))
				.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().position(lever), Direction.DOWN);
		scene.idle(15);
		scene.world().toggleRedstonePower(util.select().position(lever));
		scene.effects().indicateRedstone(lever);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.LIT, true).setValue(ForgeBlock.HEAT, 1), false);
		scene.overlay().showText(80)
				.text("Give it a redstone signal and the fuelled forge lights; it burns while the signal stays on and fuel lasts")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(lever))
				.placeNearTarget();
		scene.idle(90);

		scene.world().toggleRedstonePower(util.select().position(lever));
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.LIT, false).setValue(ForgeBlock.HEAT, 0), false);
		scene.overlay().showText(60)
				.text("Cutting the signal puts it out")
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(70);

		scene.world().toggleRedstonePower(util.select().position(lever));
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.LIT, true).setValue(ForgeBlock.HEAT, 2), false);
		scene.overlay().showText(80)
				.text("Bellows can push it to twice its fuel's temperature, where the stone forge reaches one and a half times")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Schematic bellows: bellows at the west side of a lit stone forge, pointing at it */
	public static void bellows(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos forge = util.grid().at(2, 1, 2);
		BlockPos bellows = util.grid().at(1, 1, 2);
		scene.title("bellows", "Using Bellows");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(forge), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(bellows), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(70)
				.text("Bellows go beside a forge, pointing at it. They point away from you when placed")
				.pointAt(util.vector().topOf(bellows))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(bellows), Pointing.DOWN, 40).rightClick();
		scene.idle(10);
		scene.effects().emitParticles(util.vector().topOf(forge), scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, util.vector().of(0, 0.02, 0)), 5, 2);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.HEAT, 2), false);
		scene.overlay().showText(80)
				.text("Right-click them, or jump onto them, to pump. Each pump heats a burning forge quickly, up to one and a half times its fuel's temperature")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(40);
		scene.overlay().showControls(util.vector().topOf(bellows), Pointing.DOWN, 40).rightClick();
		scene.idle(10);
		scene.effects().emitParticles(util.vector().topOf(forge), scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, util.vector().of(0, 0.02, 0)), 5, 2);
		scene.world().modifyBlock(forge, s -> s.setValue(ForgeBlock.HEAT, 3), false);
		scene.idle(40);

		scene.overlay().showText(80)
				.text("Forges next to the pumped one get most of the boost too, and the advanced forge goes up to twice its fuel's temperature")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(70)
				.text("Bellows also work through one solid block between them and the forge")
				.pointAt(util.vector().blockSurface(bellows, Direction.EAST))
				.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}
}
