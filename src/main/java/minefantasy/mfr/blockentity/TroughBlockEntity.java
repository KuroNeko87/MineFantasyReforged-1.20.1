/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.heating.IQuenchBlock;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wooden trough (1.12.2 TileEntityTrough): holds water for quenching. Capacity grows with the wood's tier
 * ((tier x 4 + 4) x 8 units, a bucket is 16), and rain tops it up.
 */
public class TroughBlockEntity extends SyncedBlockEntity implements IQuenchBlock {

	public static final int BUCKET = 16;
	public static final int BOTTLE = 1;
	private static final String SCRAP_WOOD = "scrap_wood";

	private String material = SCRAP_WOOD;
	private int fill;

	public TroughBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.TROUGH.get(), pos, state);
	}

	public CustomMaterial getMaterial()
	{
		CustomMaterial found = CustomMaterialRegistry.getMaterial(material);
		return found != CustomMaterialRegistry.NONE ? found : CustomMaterialRegistry.getMaterial(SCRAP_WOOD);
	}

	public void setMaterial(CustomMaterial material)
	{
		if (material != CustomMaterialRegistry.NONE)
		{
			this.material = material.getName();
			sendUpdate();
		}
	}

	public int getCapacity()
	{
		CustomMaterial wood = getMaterial();
		int tier = wood != CustomMaterialRegistry.NONE ? wood.getTier() : 0;
		return (tier * 4 + 4) * 8;
	}

	public int getFill()
	{
		return fill;
	}

	public boolean isFull()
	{
		return fill >= getCapacity();
	}

	public void addWater(int amount)
	{
		fill = Math.min(getCapacity(), fill + amount);
		sendUpdate();
	}

	public void removeWater(int amount)
	{
		fill = Math.max(0, fill - amount);
		sendUpdate();
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, TroughBlockEntity trough)
	{
		if (level.getGameTime() % 100 == 0 && level.isRainingAt(pos.above()) && !trough.isFull())
			trough.addWater(1);
	}

	@Override
	public boolean canQuench()
	{
		return fill > 0;
	}

	@Override
	public float quench()
	{
		if (fill <= 0)
			return -1F;
		removeWater(1);
		return 0F;
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putInt("fill", fill);
		tag.putString("material", material);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		fill = tag.getInt("fill");
		if (tag.contains("material"))
			material = tag.getString("material");
	}

	/** The wood colour is a block tint: redraw when the material arrives */
	@Override
	public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet)
	{
		super.onDataPacket(connection, packet);
		if (level != null && level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
	}
}
