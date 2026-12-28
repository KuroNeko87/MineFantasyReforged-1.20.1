/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder.scenes;

import minefantasy.mfr.block.AnvilBlock;
import minefantasy.mfr.blockentity.TroughBlockEntity;
import minefantasy.mfr.init.MFRItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Smithing scenes. The anvil (AnvilBlock / AnvilBlockEntity): hot metal laid out on the grid, the quality marker pushed
 * by right and left hammer clicks, superior and damaged results, tool and anvil tiers, upsetting. Quenching
 * (TroughBlock / TroughBlockEntity, TongsItem, HotItem, Quenching): troughs filled with buckets and bottles, tongs
 * quenching there without damage, the hardcore quench costs elsewhere.
 */
public final class SmithingScenes {

	private SmithingScenes() {}

	/** Schematic anvil: a lit stone forge and a stone anvil */
	public static void anvil(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos forge = util.grid().at(1, 1, 2);
		BlockPos anvil = util.grid().at(3, 1, 2);
		scene.title("anvil", "Forging on an Anvil");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(anvil), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
				.text("Metal is shaped on an anvil. Its tier, from stone up to the coloured steels, decides which recipes it can make")
				.pointAt(util.vector().topOf(anvil))
				.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(forge), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(forge), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_TONGS.get()));
		scene.overlay().showText(80)
				.text("Metal is worked hot: above its workable temperature but below its unstable one. Bring it over from the forge with tongs")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(forge))
				.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(anvil), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_TONGS.get()));
		scene.world().modifyBlock(anvil, s -> s.setValue(AnvilBlock.LIT, true), false);
		scene.overlay().showText(90)
				.text("Right-click the top with the tongs to lay the hot piece on the anvil's grid, or open the anvil with an empty hand and arrange the pieces in the recipe's shape")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(anvil))
				.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(50)
				.text("The anvil glows while hot metal is on it")
				.pointAt(util.vector().topOf(anvil))
				.placeNearTarget();
		scene.idle(60);

		scene.overlay().showControls(util.vector().topOf(anvil), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_HAMMER.get()));
		scene.overlay().showText(100)
				.text("Strike the top with a hammer. Right-click pushes the quality marker one way, left-click the other, by an amount that changes every craft")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(anvil))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(100)
				.text("Keep the marker inside the threshold: near the centre makes a superior item, past the threshold the item comes out damaged, off the end the work is ruined")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(anvil))
				.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(90)
				.text("A hammer of a lower tier than the recipe asks for doubles every push. Sneak and left-click to upset the work back a step")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(anvil))
				.placeNearTarget();
		scene.idle(100);

		scene.world().modifyBlock(anvil, s -> s.setValue(AnvilBlock.LIT, false), false);
		scene.overlay().showControls(util.vector().topOf(anvil), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_TONGS.get()));
		scene.overlay().showText(80)
				.text("Take the result with tongs. Some come out hot and still need quenching")
				.pointAt(util.vector().topOf(anvil))
				.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Schematic quenching: an empty oak trough */
	public static void quenching(SceneBuilder scene, SceneBuildingUtil util)
	{
		BlockPos trough = util.grid().at(2, 1, 2);
		scene.title("quenching", "Quenching Hot Metal");
		scene.showBasePlate();
		scene.idle(10);
		scene.world().showSection(util.select().position(trough), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showControls(util.vector().topOf(trough), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(Items.WATER_BUCKET));
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(util.select().position(trough), TroughBlockEntity.class, nbt -> nbt.putInt("fill", 16));
		scene.overlay().showText(80)
				.text("A trough holds water for quenching. Fill it with water buckets or bottles; rain tops it up, and better wood holds more")
				.pointAt(util.vector().topOf(trough))
				.placeNearTarget();
		scene.idle(40);
		scene.world().modifyBlockEntityNBT(util.select().position(trough), TroughBlockEntity.class, nbt -> nbt.putInt("fill", 32));
		scene.idle(50);

		scene.overlay().showControls(util.vector().topOf(trough), Pointing.DOWN, 50).rightClick()
				.withItem(new ItemStack(MFRItems.STONE_TONGS.get()));
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(util.select().position(trough), TroughBlockEntity.class, nbt -> nbt.putInt("fill", 31));
		scene.overlay().showText(90)
				.text("Right-click it with tongs holding hot metal to quench it. Quenching this way costs a little water and never harms the item")
				.attachKeyFrame()
				.pointAt(util.vector().topOf(trough))
				.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
				.text("With the hardcore quench option, on by default, quenching a tool or weapon any other way damages it")
				.attachKeyFrame()
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(trough))
				.placeNearTarget();
		scene.idle(90);
		scene.overlay().showText(90)
				.text("A water source costs a quarter of its durability and is used up, a cauldron a tenth, a bare hand half or more")
				.colored(PonderPalette.RED)
				.pointAt(util.vector().topOf(trough))
				.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}
