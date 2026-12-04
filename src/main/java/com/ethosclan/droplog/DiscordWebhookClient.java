package com.ethosclan.droplog;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Sends messages to a Discord webhook. All requests are queued on OkHttp's
 * own thread pool, never on the client thread.
 */
@Slf4j
@Singleton
public class DiscordWebhookClient
{
	static final String SCREENSHOT_NAME = "drop.png";
	private static final MediaType PNG = MediaType.parse("image/png");
	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
	private static final int EMBED_COLOR = 0xD4AF37; // gold

	private final OkHttpClient okHttpClient;
	private final Gson gson;

	@Inject
	DiscordWebhookClient(OkHttpClient okHttpClient, Gson gson)
	{
		this.okHttpClient = okHttpClient;
		this.gson = gson;
	}

	/**
	 * Returns the URL if it looks like a real Discord webhook, otherwise null.
	 * This stops us sending anything to a host that isn't Discord by mistake.
	 */
	@Nullable
	public static HttpUrl parseWebhookUrl(String url)
	{
		if (url == null)
		{
			return null;
		}
		HttpUrl parsed = HttpUrl.parse(url.trim());
		if (parsed == null || !parsed.isHttps())
		{
			return null;
		}
		String host = parsed.host();
		boolean discordHost = host.equals("discord.com") || host.equals("discordapp.com")
			|| host.equals("ptb.discord.com") || host.equals("canary.discord.com");
		if (!discordHost || !parsed.encodedPath().startsWith("/api/webhooks/"))
		{
			return null;
		}
		return parsed;
	}

	/**
	 * Builds the webhook JSON: one embed with a title, text, an item icon and
	 * (if a screenshot is attached) the screenshot as the embed image.
	 */
	JsonObject buildPayload(String title, String description, int iconItemId, boolean withScreenshot)
	{
		JsonObject embed = new JsonObject();
		embed.addProperty("title", title);
		embed.addProperty("description", description);
		embed.addProperty("color", EMBED_COLOR);

		if (iconItemId > 0)
		{
			JsonObject thumbnail = new JsonObject();
			thumbnail.addProperty("url", "https://static.runelite.net/cache/item/icon/" + iconItemId + ".png");
			embed.add("thumbnail", thumbnail);
		}

		if (withScreenshot)
		{
			JsonObject image = new JsonObject();
			image.addProperty("url", "attachment://" + SCREENSHOT_NAME);
			embed.add("image", image);
		}

		JsonObject footer = new JsonObject();
		footer.addProperty("text", "Ethos Clan plugin");
		embed.add("footer", footer);

		JsonArray embeds = new JsonArray();
		embeds.add(embed);

		JsonObject payload = new JsonObject();
		payload.add("embeds", embeds);
		// Don't let item or NPC names ping anyone
		JsonObject allowedMentions = new JsonObject();
		allowedMentions.add("parse", new JsonArray());
		payload.add("allowed_mentions", allowedMentions);
		return payload;
	}

	/**
	 * Posts an embed to the webhook. {@code screenshotPng} may be null.
	 * {@code onDone} is called on an OkHttp thread with true if Discord accepted it.
	 */
	public void send(HttpUrl webhook, String title, String description, int iconItemId,
		@Nullable byte[] screenshotPng, Consumer<Boolean> onDone)
	{
		JsonObject payload = buildPayload(title, description, iconItemId, screenshotPng != null);
		String json = gson.toJson(payload);

		RequestBody body;
		if (screenshotPng != null)
		{
			body = new MultipartBody.Builder()
				.setType(MultipartBody.FORM)
				.addFormDataPart("payload_json", json)
				.addFormDataPart("file", SCREENSHOT_NAME, RequestBody.create(PNG, screenshotPng))
				.build();
		}
		else
		{
			body = RequestBody.create(JSON, json);
		}

		Request request = new Request.Builder()
			.url(webhook)
			.post(body)
			.build();

		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("Discord webhook request failed", e);
				onDone.accept(false);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (response)
				{
					if (!response.isSuccessful())
					{
						log.debug("Discord webhook returned HTTP {}", response.code());
					}
					onDone.accept(response.isSuccessful());
				}
			}
		});
	}
}
