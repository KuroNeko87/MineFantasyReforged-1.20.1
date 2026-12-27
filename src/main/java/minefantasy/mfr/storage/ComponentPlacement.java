/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.storage;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Setting items down on the ground (1.12.2 ItemComponentMFR.setStoragePlacement and onItemUseFirst): bars, timber,
 * sheets, pots, jugs and huge plates right-clicked onto the top of a solid block make a pile there. One goes down at a
 * time, or as many as fit when sneaking; a full pile takes another on top.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class ComponentPlacement {

	/** How a pile is drawn and how many it holds (1.12.2 Constants.StorageTextures and BlockComponent.getStorageSize) */
	public enum Shape implements StringRepresentable {
		BAR("bar", 64),
		PLANK("plank", 64),
		POT("pot", 64),
		JUG("jug", 32),
		SHEET("sheet", 16),
		BIGPLATE("bigplate", 8);

		private final String name;
		private final int max;

		Shape(String name, int max)
		{
			this.name = name;
			this.max = max;
		}

		public int getMax()
		{
			return max;
		}

		@Override
		public String getSerializedName()
		{
			return name;
		}

		public static Shape byName(String name)
		{
			for (Shape shape : values())
				if (shape.name.equalsIgnoreCase(name))
					return shape;
			return BAR;
		}

		/** Pile height in blocks (1.12.2 TileEntityComponent.getBlockHeight) */
		public float getHeight(int count)
		{
			return switch (this)
			{
				case SHEET -> count / 16F;
				case PLANK -> eighths(count, 6, 12, 18, 24, 30, 36, 42);
				case BAR -> eighths(count, 2, 16, 18, 32, 34, 48, 50);
				case POT -> count > 48 ? 1F : count > 32 ? 0.75F : count > 16 ? 0.5F : 0.25F;
				case BIGPLATE -> Math.max(0.125F, count * 0.125F);
				case JUG -> count > 16 ? 1F : 0.5F;
			};
		}

		private static float eighths(int count, int... steps)
		{
			int layers = 1;
			for (int step : steps)
				if (count > step)
					layers++;
			return layers / 8F;
		}

		public SoundEvent getSound()
		{
			return switch (this)
			{
				case PLANK -> SoundEvents.WOOD_PLACE;
				case POT, JUG -> SoundEvents.STONE_PLACE;
				default -> SoundEvents.METAL_PLACE;
			};
		}
	}

	/** A shape and the texture under textures/models/object/component/placed_<texture>.png */
	public record Placement(Shape shape, String texture) {}

	private static Map<Item, Placement> placements;

	private ComponentPlacement() {}

	/** Which items can be set down, and how (1.12.2 MineFantasyItems setStoragePlacement calls) */
	@Nullable
	public static Placement get(Item item)
	{
		if (placements == null)
		{
			Map<Item, Placement> map = new HashMap<>();
			map.put(MFRItems.BAR.get(), new Placement(Shape.BAR, "bar"));
			map.put(MFRItems.INGOT_MOULD.get(), new Placement(Shape.BAR, "mould"));
			map.put(MFRItems.STRONG_BRICK.get(), new Placement(Shape.BAR, "firebrick"));
			map.put(MFRItems.TIMBER.get(), new Placement(Shape.PLANK, "plank"));
			map.put(MFRItems.TIMBER_CUT.get(), new Placement(Shape.PLANK, "plankcut"));
			map.put(MFRItems.TIMBER_PANE.get(), new Placement(Shape.SHEET, "woodpane"));
			map.put(MFRItems.CHAIN_MESH.get(), new Placement(Shape.SHEET, "mail"));
			map.put(MFRItems.SCALE_MESH.get(), new Placement(Shape.SHEET, "scale"));
			map.put(MFRItems.SPLINT_MESH.get(), new Placement(Shape.SHEET, "splint"));
			map.put(MFRItems.PLATE.get(), new Placement(Shape.SHEET, "plate"));
			map.put(MFRItems.PLATE_HUGE.get(), new Placement(Shape.BIGPLATE, "bigplate"));
			map.put(MFRItems.PIE_TRAY.get(), new Placement(Shape.BIGPLATE, "tray"));
			map.put(MFRItems.CLAY_POT.get(), new Placement(Shape.POT, "pot"));
			map.put(MFRItems.JUG_EMPTY.get(), new Placement(Shape.JUG, "jug"));
			map.put(MFRItems.JUG_WATER.get(), new Placement(Shape.JUG, "jugwater"));
			map.put(MFRItems.JUG_MILK.get(), new Placement(Shape.JUG, "jugmilk"));
			map.put(MFRItems.JUG_PLANT_OIL.get(), new Placement(Shape.JUG, "jugoil"));
			placements = map;
		}
		return placements.get(item);
	}

	/** Something can stand on this: a solid top, or a full pile (1.12.2 BlockComponent.canBuildOn) */
	public static boolean canBuildOn(BlockGetter level, BlockPos pos)
	{
		if (level.getBlockEntity(pos) instanceof ComponentBlockEntity pile)
			return pile.isFull();
		return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event)
	{
		if (event.getHand() != InteractionHand.MAIN_HAND)
			return;
		Player player = event.getEntity();
		ItemStack held = event.getItemStack();
		if (held.is(MFRItems.PERSISTENT_COMPONENT_FLAG.get()))
		{
			placeFlag(event, player, held);
			return;
		}
		Placement placement = held.isEmpty() ? null : get(held.getItem());
		if (placement == null)
			return;
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		Direction face = event.getFace();
		BlockState clicked = level.getBlockState(pos);
		if (level.getBlockEntity(pos) instanceof ComponentBlockEntity pile)
		{
			// Add to a pile of the same thing (also while sneaking, when the block's own use is skipped)
			if (pile.canAdd(held))
			{
				if (!level.isClientSide)
					pile.add(player, held);
				succeed(event, level);
				return;
			}
			if (face != Direction.UP || !pile.isFull())
				return;
		}
		else if (face != Direction.UP || level.getBlockEntity(pos) != null || clicked.getMenuProvider(level, pos) != null
				|| !canBuildOn(level, pos))
			return;
		BlockPos above = pos.above();
		if (!level.getBlockState(above).canBeReplaced() || !level.getFluidState(above).isEmpty()
				|| !player.mayUseItemAt(above, face, held))
			return;
		if (!level.isClientSide)
			place(level, above, player, held, placement);
		succeed(event, level);
	}

	/**
	 * The persistent component flag (1.12.2 ItemPersistentComponentMarker): on a pile, makes it persistent; on a solid
	 * top, sets down an empty persistent pile
	 */
	private static void placeFlag(PlayerInteractEvent.RightClickBlock event, Player player, ItemStack held)
	{
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		Direction face = event.getFace();
		BlockState clicked = level.getBlockState(pos);
		if (level.getBlockEntity(pos) instanceof ComponentBlockEntity pile && !pile.isPersistent()
				&& !(face == Direction.UP && pile.isFull()))
		{
			if (!level.isClientSide)
			{
				level.setBlock(pos, clicked.setValue(ComponentBlock.PERSIST, true), 3);
				if (!player.getAbilities().instabuild)
					held.shrink(1);
				level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
			}
			succeed(event, level);
			return;
		}
		if (face != Direction.UP || (level.getBlockEntity(pos) != null && !(level.getBlockEntity(pos) instanceof ComponentBlockEntity))
				|| clicked.getMenuProvider(level, pos) != null || !canBuildOn(level, pos))
			return;
		BlockPos above = pos.above();
		if (!level.getBlockState(above).canBeReplaced() || !level.getFluidState(above).isEmpty() || !player.mayUseItemAt(above, face, held))
			return;
		if (!level.isClientSide)
		{
			BlockState state = MFRBlocks.COMPONENT.get().defaultBlockState()
					.setValue(ComponentBlock.FACING, player.getDirection().getOpposite()).setValue(ComponentBlock.PERSIST, true);
			if (level.setBlock(above, state, 3) && level.getBlockEntity(above) instanceof ComponentBlockEntity pile)
			{
				pile.setItem(held.copyWithCount(1), new Placement(Shape.BAR, "bar"));
				if (!player.getAbilities().instabuild)
					held.shrink(1);
				level.playSound(null, above, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
			}
		}
		succeed(event, level);
	}

	private static void succeed(PlayerInteractEvent.RightClickBlock event, Level level)
	{
		event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
		event.setCanceled(true);
	}

	private static void place(Level level, BlockPos pos, Player player, ItemStack held, Placement placement)
	{
		BlockState state = MFRBlocks.COMPONENT.get().defaultBlockState()
				.setValue(ComponentBlock.FACING, player.getDirection().getOpposite());
		if (!level.setBlock(pos, state, 3) || !(level.getBlockEntity(pos) instanceof ComponentBlockEntity pile))
			return;
		int amount = Math.min(player.isShiftKeyDown() ? held.getCount() : 1, placement.shape().getMax());
		pile.setItem(held.copyWithCount(amount), placement);
		if (!player.getAbilities().instabuild)
			held.shrink(amount);
		level.playSound(null, pos, placement.shape().getSound(), SoundSource.BLOCKS, 0.8F, 1.1F);
	}
}
