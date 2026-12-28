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
 * Research (ResearchBenchBlock / ResearchBenchBlockEntity): an artefact in the bench, study clicks on the top that
 * count fully only between swings, +10 percent per bookshelf within 8 blocks, artefacts counting toward a research
 * whose skills and parent research the player has, talismans finishing a study at once.
 */
public final class ResearchScenes {

	private ResearchScenes() {}

	/** Schematic research_bench: a research bench and two bookshelves */
	public static void researchBench(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos bench = util.grid().at(2, 1, 2);
		scene.title("research_bench", "Researching Artefacts");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(bench), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(70)
				.text("Research unlocks recipes. It is done at a research bench, by studying artefacts: items tied to a research")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().blockSurface(bench, Direction.WEST), Pointing.RIGHT, 50).rightClick()
				.withItem(new ItemStack(Items.COPPER_INGOT));
		scene.overlay().showText(80)
				.text("Right-click the side of the bench to open it and put an artefact in, such as a copper ingot for Bronze Smithing")
				.attachKeyFrame()
				.pointAt(util.vector().blockSurface(bench, Direction.WEST))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(bench), Pointing.DOWN, 60).rightClick();
		scene.overlay().showText(90)
				.text("Then click the top of the bench, again and again, to study it. A click only counts fully once your arm has finished its last swing")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(0, 1, 0), Direction.DOWN);
		scene.world().showSection(util.select().position(4, 1, 0), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
				.text("Each bookshelf within eight blocks makes studying a tenth faster")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(0, 1, 0))
				.placeNearTarget();
		scene.idle(80);

		scene.overlay().showText(90)
				.text("A finished study counts the artefact toward its research. Some research needs several artefacts, certain skill levels or another research first")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(bench), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.TALISMAN_LESSER.get()));
		scene.overlay().showText(80)
				.text("Studying with a talisman in hand finishes at once. A lesser talisman is used up, a greater one is not")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(60)
				.text("The bench needs free space above it")
				.pointAt(util.vector().topOf(bench))
				.placeNearTarget();
		scene.idle(70);
		scene.markAsFinished();
	}
}
