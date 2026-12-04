package com.ethosclan;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Units;

@ConfigGroup(EthosConfig.GROUP)
public interface EthosConfig extends Config
{
	String GROUP = "ethosclan";

	@ConfigItem(
		keyName = "showWelcome",
		name = "Welcome message",
		description = "Show an Ethos welcome message in the chatbox when you log in",
		position = 0
	)
	default boolean showWelcome()
	{
		return true;
	}

	@ConfigSection(
		name = "Drop logging",
		description = "Post your valuable drops to the clan Discord",
		position = 10
	)
	String dropLogSection = "dropLog";

	@ConfigItem(
		keyName = "dropLogEnabled",
		name = "Post drops to Discord",
		description = "Send valuable drops to the Discord webhook below",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		section = dropLogSection,
		position = 0
	)
	default boolean dropLogEnabled()
	{
		return false;
	}

	@ConfigItem(
		keyName = "dropLogWebhook",
		name = "Discord webhook URL",
		description = "The webhook link from your clan's Discord drops channel (Channel settings > Integrations > Webhooks)",
		secret = true,
		section = dropLogSection,
		position = 1
	)
	default String dropLogWebhook()
	{
		return "";
	}

	@Units(" gp")
	@ConfigItem(
		keyName = "dropLogMinValue",
		name = "Minimum value",
		description = "Only post items worth at least this much (Grand Exchange price, or high alch value if untradeable)",
		section = dropLogSection,
		position = 2
	)
	default int dropLogMinValue()
	{
		return 1_000_000;
	}

	@ConfigItem(
		keyName = "dropLogScreenshot",
		name = "Attach screenshot",
		description = "Attach a screenshot of your game to the Discord post",
		section = dropLogSection,
		position = 3
	)
	default boolean dropLogScreenshot()
	{
		return true;
	}
}
