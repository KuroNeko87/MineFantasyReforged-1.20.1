/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.storage;

import minefantasy.mfr.archery.CrossbowItem;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.tool.CrafterToolItem;
import minefantasy.mfr.tool.DigTool;
import minefantasy.mfr.tool.ForgedToolItem;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.weapon.WeaponItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The tool rack's four hooks (1.12.2 TileEntityRack). Tools and weapons hang on it; long weapons need a rack below
 * them (two-block weapons) or above and below (polearms).
 */
public class RackBlockEntity extends WoodDecorBlockEntity {

	public static final int SLOTS = 4;

	private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public RackBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.RACK.get(), pos, state);
	}

	public ItemStack getItem(int slot)
	{
		return items.get(slot);
	}

	public void setItem(int slot, ItemStack stack)
	{
		items.set(slot, stack);
		sendUpdate();
	}

	/**
	 * How an item hangs on the rack (1.12.2 IRackItem): its size, its offset from the hook (x for racks facing east
	 * or west, z for north or south, y upwards), its tilt on top of the usual 45 degrees, and whether it turns to
	 * face the other way on east and west racks.
	 */
	public record RackProfile(float scale, float offsetX, float offsetY, float offsetZ, float rotation, boolean flip) {
		public static final RackProfile DEFAULT = new RackProfile(1F, 0F, 0F, 0F, 0F, false);
	}

	public static RackProfile getProfile(ItemStack stack)
	{
		Item item = stack.getItem();
		if (item instanceof WeaponItem weapon)
			return switch (weapon.getType())
			{
				case SPEAR, LANCE -> new RackProfile(3F, 0F, 2F, -0.1F, 90F, false);
				case HALBEARD -> new RackProfile(3F, 0F, 2F, -0.1F, 90F, true);
				case GREATSWORD, BATTLEAXE, WARHAMMER -> new RackProfile(2F, 0F, 2F, -0.1F, 90F, true);
				case KATANA -> new RackProfile(1F, 0F, 0F, 0F, 0F, true);
				default -> RackProfile.DEFAULT;
			};
		if (item instanceof ForgedToolItem tool && tool.getKind() == DigTool.SCYTHE)
			return new RackProfile(2F, 1.5F, 1.7F, 0.05F, 90F, true);
		if (item instanceof ForgedToolItem tool && tool.getKind() == DigTool.LUMBER)
			return new RackProfile(2F, 1.5F, 1.8F, 0.05F, 90F, true);
		if (item instanceof CrafterToolItem tool && tool.getToolType(stack) == Tool.SAW)
			return new RackProfile(1F, 0.45F, 1F, 0.5F, 90F, false);
		if (item instanceof CrafterToolItem tool && tool.getToolType(stack) == Tool.BRUSH)
			return new RackProfile(1F, 1.18F, -0.65F, 1.10F, -90F, false);
		return RackProfile.DEFAULT;
	}

	/** How big an item is drawn on the rack (1.12.2 IRackItem.getScale) */
	public static float getRackScale(ItemStack stack)
	{
		return getProfile(stack).scale();
	}

	public boolean canHang(ItemStack stack)
	{
		if (stack.isEmpty() || stack.getItem() instanceof BlockItem || stack.getItem() instanceof ArmorItem
				|| stack.getItem() instanceof CrossbowItem)
			return false;
		float scale = getRackScale(stack);
		if (scale > 1.5F && !hasRack(-1))
			return false;
		if (scale > 2.5F && !hasRack(1))
			return false;
		return stack.isDamageableItem();
	}

	private boolean hasRack(int dy)
	{
		return level != null && level.getBlockEntity(worldPosition.above(dy)) instanceof RackBlockEntity;
	}

	public void dropContents()
	{
		if (level != null)
			Containers.dropContents(level, worldPosition, items);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		ContainerHelper.saveAllItems(tag, items, true);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		for (int i = 0; i < SLOTS; i++)
			items.set(i, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items);
	}
}
