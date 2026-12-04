package com.ethosclan.droplog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class DropMessageTest
{
	private static final LootItem WHIP = new LootItem(4151, "Abyssal whip", 1, 1_600_000);
	private static final LootItem LEGS = new LootItem(1079, "Rune platelegs", 2, 38_000);
	private static final LootItem BONES = new LootItem(526, "Bones", 1, 100);
	private static final LootItem WORTHLESS = new LootItem(1, "Junk", 1, 0);

	@Test
	public void keepsOnlyItemsAboveThresholdMostValuableFirst()
	{
		List<LootItem> result = DropMessage.valuableItems(Arrays.asList(BONES, LEGS, WHIP), 50_000);
		assertEquals(Arrays.asList(WHIP, LEGS), result);
	}

	@Test
	public void zeroThresholdSkipsWorthlessItems()
	{
		List<LootItem> result = DropMessage.valuableItems(Arrays.asList(WORTHLESS, BONES), 0);
		assertEquals(Arrays.asList(BONES), result);
	}

	@Test
	public void descriptionListsItemsAndSource()
	{
		String text = DropMessage.description(Arrays.asList(WHIP, LEGS), "Abyssal demon", 124);
		assertEquals("**Abyssal whip** (1,600,000 gp)\n"
			+ "**2 x Rune platelegs** (76,000 gp)\n"
			+ "\nFrom: Abyssal demon (level 124)", text);
	}

	@Test
	public void descriptionWithoutCombatLevel()
	{
		String text = DropMessage.description(Arrays.asList(WHIP), "Chambers of Xeric", 0);
		assertTrue(text.endsWith("From: Chambers of Xeric"));
	}

	@Test
	public void escapesDiscordMarkdown()
	{
		assertEquals("a\\*b\\_c", DropMessage.escape("a*b_c"));
	}

	@Test
	public void acceptsOnlyDiscordWebhookUrls()
	{
		assertNotNull(DiscordWebhookClient.parseWebhookUrl("https://discord.com/api/webhooks/123/abc"));
		assertNotNull(DiscordWebhookClient.parseWebhookUrl("  https://discordapp.com/api/webhooks/123/abc  "));
		assertNull(DiscordWebhookClient.parseWebhookUrl("http://discord.com/api/webhooks/123/abc"));
		assertNull(DiscordWebhookClient.parseWebhookUrl("https://example.com/api/webhooks/123/abc"));
		assertNull(DiscordWebhookClient.parseWebhookUrl("https://discord.com/channels/123"));
		assertNull(DiscordWebhookClient.parseWebhookUrl(""));
	}
}
