/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest.reference;

/**
 * One heating step of a hot item in the 1.12.2 forge (TileEntityForge.modifyItem, v0.3.9, every 20 ticks):
 * <pre>
 * if (temperature != 0) {
 *     if (temp > temperature) temp = (int) temperature;
 *     else { int increase = (int) (temperature / (20F * (1F + count / 16F)));
 *            temp = temp >= temperature - increase ? (int) temperature : temp + increase; }
 * }
 * if (temp >= 0) setTemp(max(0, temp));
 * if (temperature <= 0) setTemp(getTemp() - 10);   // cooled into the cold item at <= 0
 * </pre>
 * Returns the new item temperature; a value <= 0 after a cooling step means the item turned back into the cold one.
 */
public final class UpstreamForge {

	private UpstreamForge() {}

	public static int step(int temp, float temperature, int count)
	{
		if (temperature != 0)
		{
			if (temp > temperature)
				temp = (int) temperature;
			else
			{
				int increase = (int) (temperature / (20F * (1F + count / 16F)));
				temp = temp >= temperature - increase ? (int) temperature : temp + increase;
			}
		}
		if (temp >= 0)
			temp = Math.max(0, temp);
		if (temperature <= 0)
			temp -= 10;
		return temp;
	}
}
