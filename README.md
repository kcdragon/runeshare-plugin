# RuneShare

[RuneShare](https://osrs.runeshare.app/) is a plugin and website for sharing and discovering Old School RuneScape bank tag tabs for various tasks.

## Setup

Sign up for a RuneShare account [here](https://osrs.runeshare.app/) using your Google Account.

Not sure what to share yet? Browse [setups by boss and activity](https://osrs.runeshare.app/setups), or find the [bank tabs for every OSRS Wiki strategy guide](https://osrs.runeshare.app/guides).

<img src="/docs/google-single-sign-on.png" alt="Google Single Sign On" width="300" />

Create an API token [here](https://osrs.runeshare.app/api_tokens). Don't share this token with anyone. This token is unique for each user.

<img src="/docs/api-token-1.png" alt="API Token Step 1" height="75" />
<img src="/docs/api-token-2.png" alt="API Token Step 2" height="75" />
<img src="/docs/api-token-3.png" alt="API Token Step 3" height="75" />

Install the RuneShare RuneLite plugin. Copy that token into the RuneShare settings in RuneLite.

<img src="/docs/runelite-api-token-setting.png" alt="Runelite API Token Setting" width="300" />

Check "Auto Save?" if you want to automatically save each bank tag tab in RuneShare.

<img src="/docs/runelite-auto-save-setting.png" alt="Runelite Auto Save Setting" width="300" />

## Task sessions

Track your XP per hour on RuneShare. Attack an NPC, or start a skilling activity RuneShare tracks, such as chopping a tree, mining a rock or fishing, and the RuneShare panel shows what it will track, such as "Woodcutting: Yew trees" or "Fishing: Lobsters". Press Start Session, and your XP rates appear on your [Task Sessions](https://osrs.runeshare.app/live_task_session) page as you go. Press Stop Session when you're done.

What the plugin sends, with your API token:

- **Before you start a session:** when you click an object or NPC, the plugin asks RuneShare whether that's an activity it tracks, so Start Session shows straight away. It sends the object or NPC id and the option you clicked (such as "Chop down"), nothing else. Answers are remembered, so the same thing isn't asked about on every click. This happens even with the panel closed, so RuneShare can add new activities without a plugin update.
- **During a session:** every 30 seconds at most, your total XP: the combat skills for a fight, every skill for a skilling activity. Your location is only sent at Start, and only with Share Location on.
