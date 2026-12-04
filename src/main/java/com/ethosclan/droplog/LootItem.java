package com.ethosclan.droplog;

import lombok.Value;

/**
 * One stack of items from a loot event, with its price already looked up.
 */
@Value
public class LootItem
{
	int id;
	String name;
	int quantity;
	long unitPrice;

	public long getTotalValue()
	{
		return unitPrice * quantity;
	}
}
