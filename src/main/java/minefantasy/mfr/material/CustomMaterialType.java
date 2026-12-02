/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.material;

import net.minecraft.util.StringRepresentable;

public enum CustomMaterialType implements StringRepresentable {
	WOOD_MATERIAL("wood_types"),
	METAL_MATERIAL("metal_types"),
	LEATHER_MATERIAL("leather_types"),
	NONE("");

	private final String fileName;

	CustomMaterialType(String fileName)
	{
		this.fileName = fileName;
	}

	/** File (without .json) the materials of this type are read from, e.g. metal_types.json */
	public String getFileName()
	{
		return fileName;
	}

	/** Lower case name, also the key of the material array inside the file ("metal_material") */
	public String getName()
	{
		return name().toLowerCase();
	}

	@Override
	public String getSerializedName()
	{
		return getName();
	}

	public static CustomMaterialType byName(String name)
	{
		for (CustomMaterialType type : values())
			if (type.getName().equals(name))
				return type;
		return NONE;
	}
}
