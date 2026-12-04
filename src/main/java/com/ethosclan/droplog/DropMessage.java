package com.ethosclan.droplog;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.client.util.QuantityFormatter;

/**
 * Pure helpers for deciding which items to post and how the Discord text reads.
 * Kept free of RuneLite services so it can be unit tested.
 */
public final class DropMessage
{
	private DropMessage()
	{
	}

	/**
	 * Returns the stacks worth at least {@code minValue}, most valuable first.
	 */
	public static List<LootItem> valuableItems(Collection<LootItem> items, long minValue)
	{
		return items.stream()
			.filter(item -> item.getTotalValue() > 0 && item.getTotalValue() >= minValue)
			.sorted(Comparator.comparingLong(LootItem::getTotalValue).reversed())
			.collect(Collectors.toCollection(ArrayList::new));
	}

	public static String title(String playerName)
	{
		return playerName + " got a drop!";
	}

	/**
	 * Builds the body of the Discord embed, e.g.
	 * <pre>
	 * **Abyssal whip** (1,600,000 gp)
	 * **2 x Rune platelegs** (76,000 gp)
	 *
	 * From: Abyssal demon (level 124)
	 * </pre>
	 */
	public static String description(List<LootItem> items, String source, int combatLevel)
	{
		StringBuilder sb = new StringBuilder();
		for (LootItem item : items)
		{
			sb.append("**");
			if (item.getQuantity() > 1)
			{
				sb.append(QuantityFormatter.formatNumber(item.getQuantity())).append(" x ");
			}
			sb.append(escape(item.getName()))
				.append("** (")
				.append(QuantityFormatter.formatNumber(item.getTotalValue()))
				.append(" gp)\n");
		}

		if (source != null && !source.isEmpty())
		{
			sb.append("\nFrom: ").append(escape(source));
			if (combatLevel > 0)
			{
				sb.append(" (level ").append(combatLevel).append(')');
			}
		}
		return sb.toString().trim();
	}

	public static long totalValue(List<LootItem> items)
	{
		return items.stream().mapToLong(LootItem::getTotalValue).sum();
	}

	/**
	 * Escapes Discord markdown so item or NPC names can't break formatting.
	 */
	static String escape(String text)
	{
		return text.replaceAll("([*_~`|>\\\\])", "\\\\$1");
	}
}
