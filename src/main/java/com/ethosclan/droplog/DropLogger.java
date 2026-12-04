package com.ethosclan.droplog;

import com.ethosclan.EthosConfig;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Player;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.ui.DrawManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.QuantityFormatter;
import okhttp3.HttpUrl;

/**
 * Watches loot events and posts valuable drops to the clan Discord webhook.
 */
@Slf4j
@Singleton
public class DropLogger
{
	private static final String CHAT_PREFIX = "Ethos: ";

	private final Client client;
	private final ClientThread clientThread;
	private final EthosConfig config;
	private final ItemManager itemManager;
	private final DrawManager drawManager;
	private final ScheduledExecutorService executor;
	private final DiscordWebhookClient webhookClient;

	@Inject
	DropLogger(Client client, ClientThread clientThread, EthosConfig config, ItemManager itemManager,
		DrawManager drawManager, ScheduledExecutorService executor, DiscordWebhookClient webhookClient)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.config = config;
		this.itemManager = itemManager;
		this.drawManager = drawManager;
		this.executor = executor;
		this.webhookClient = webhookClient;
	}

	/**
	 * Called on the client thread whenever RuneLite's loot tracker records loot
	 * (NPC kills, raids chests, clue caskets, PvP loot and so on).
	 */
	public void onLootReceived(LootReceived event)
	{
		if (!config.dropLogEnabled())
		{
			return;
		}

		HttpUrl webhook = DiscordWebhookClient.parseWebhookUrl(config.dropLogWebhook());
		if (webhook == null)
		{
			return;
		}

		List<LootItem> items = new ArrayList<>();
		for (ItemStack stack : event.getItems())
		{
			items.add(toLootItem(stack.getId(), stack.getQuantity()));
		}

		List<LootItem> valuable = DropMessage.valuableItems(items, Math.max(0, config.dropLogMinValue()));
		if (valuable.isEmpty())
		{
			return;
		}

		String title = DropMessage.title(playerName());
		String description = DropMessage.description(valuable, event.getName(), event.getCombatLevel());
		int iconItemId = valuable.get(0).getId();
		log.debug("Posting drop to Discord: {}", valuable);

		post(webhook, title, description, iconItemId, ok ->
		{
			if (!ok)
			{
				chat("Couldn't post your drop to Discord. Check the webhook URL in the plugin settings.");
			}
		});
	}

	/**
	 * Handles the ::ethostest chat command so members can check their setup
	 * without waiting for a real drop.
	 */
	public void sendTestMessage()
	{
		if (!config.dropLogEnabled())
		{
			chat("Turn on 'Post drops to Discord' in the Ethos Clan settings first.");
			return;
		}

		HttpUrl webhook = DiscordWebhookClient.parseWebhookUrl(config.dropLogWebhook());
		if (webhook == null)
		{
			chat("That doesn't look like a Discord webhook URL. It should start with https://discord.com/api/webhooks/");
			return;
		}

		chat("Sending a test message to Discord...");
		post(webhook, playerName() + " connected the Ethos Clan plugin",
			"Drop logging is working. Drops worth at least "
				+ QuantityFormatter.formatNumber(config.dropLogMinValue())
				+ " gp will be posted here.",
			0, ok -> chat(ok ? "Test message sent. Check your Discord channel."
				: "Discord rejected the test message. Check the webhook URL in the plugin settings."));
	}

	private void post(HttpUrl webhook, String title, String description, int iconItemId, Consumer<Boolean> onDone)
	{
		if (!config.dropLogScreenshot())
		{
			webhookClient.send(webhook, title, description, iconItemId, null, onDone);
			return;
		}

		// Capture the next rendered frame, then encode it off the client thread
		drawManager.requestNextFrameListener(image ->
		{
			BufferedImage screenshot = ImageUtil.bufferedImageFromImage(image);
			executor.execute(() ->
				webhookClient.send(webhook, title, description, iconItemId, toPng(screenshot), onDone));
		});
	}

	private LootItem toLootItem(int itemId, int quantity)
	{
		int id = itemManager.canonicalize(itemId);
		ItemComposition composition = itemManager.getItemComposition(id);
		long price = itemManager.getItemPrice(id);
		if (price <= 0)
		{
			// Untradeables (e.g. some pets/uniques) have no GE price; fall back to high alch
			price = composition.getHaPrice();
		}
		return new LootItem(id, composition.getName(), quantity, price);
	}

	private String playerName()
	{
		Player player = client.getLocalPlayer();
		String name = player != null ? player.getName() : null;
		return name != null ? name : "A clan member";
	}

	private void chat(String message)
	{
		clientThread.invokeLater(() ->
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", CHAT_PREFIX + message, null));
	}

	private static byte[] toPng(BufferedImage image)
	{
		try (ByteArrayOutputStream out = new ByteArrayOutputStream())
		{
			ImageIO.write(image, "png", out);
			return out.toByteArray();
		}
		catch (IOException e)
		{
			log.debug("Couldn't encode drop screenshot", e);
			return null;
		}
	}
}
