# Ethos Clan

A RuneLite plugin for the Ethos clan.

## Planned features

1. Drop and loot logging to a Discord webhook (opt-in)
2. Clan events: Skill/Boss of the Week from Wise Old Man, bingo tracking
3. Rank and attendance tracking, clan chat tools

## Drop logging

Posts your valuable drops to a Discord channel through a webhook. It is off by default.

1. In Discord, open the drops channel's settings, then Integrations > Webhooks > New Webhook, and copy its URL.
2. In RuneLite, open the Ethos Clan settings, turn on **Post drops to Discord** and paste the URL into **Discord webhook URL**.
3. Type `::ethostest` in the chatbox to send a test post.

Drops are picked up from RuneLite's Loot Tracker plugin, so keep that plugin turned on. Any item stack worth at
least the **Minimum value** (GE price, or high alch value for untradeables) is posted, with an optional screenshot.

## Running locally

```
./gradlew run
```

This starts a RuneLite development client with the plugin loaded. To log in with a Jagex account, follow
[Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).
