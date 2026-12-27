/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Research book text markup (1.12.2 EntryPageText): ^ is a paragraph break, $h heading (dark blue, bold), $d dark
 * red, $y gold, $u underline, $r back to plain black.
 */
public final class BookText {

	private BookText() {}

	public static String format(String key)
	{
		String local = I18n.get(key);
		StringBuilder text = new StringBuilder();
		for (int i = 0; i < local.length(); i++)
		{
			char c = local.charAt(i);
			if (c == '^')
				text.append("\n\n");
			else if (c == '$' && i + 1 < local.length())
			{
				char code = local.charAt(++i);
				switch (code)
				{
					case 'h' -> text.append(ChatFormatting.DARK_BLUE).append(ChatFormatting.BOLD);
					case 'd' -> text.append(ChatFormatting.DARK_RED);
					case 'y' -> text.append(ChatFormatting.GOLD);
					case 'u' -> text.append(ChatFormatting.UNDERLINE);
					case 'r' -> text.append(ChatFormatting.RESET).append(ChatFormatting.BLACK);
					default -> text.append(c).append(code);
				}
			}
			else
				text.append(c);
		}
		return text.toString();
	}

	public static void draw(GuiGraphics graphics, Font font, String key, int x, int y, int width)
	{
		int line = 0;
		for (FormattedCharSequence sequence : font.split(Component.literal(format(key)), width))
			graphics.drawString(font, sequence, x, y + line++ * font.lineHeight, 0, false);
	}
}
