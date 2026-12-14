<div align="center">

<img src="https://forceitembattle.net/banner.png" alt="ForceItemBattle Remastered" width="640">

### Race to collect your item, get a new one, repeat. Most items when time runs out wins.

**ForceItemBattle Remastered**: the McPlayHD.net edition of Force Item Battle for Paper servers. Played and developed since 2024.

[![Paper](https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FMcPlayHDnet%2FForceItemBattle%2Fmain%2Fpaper-version.json&query=%24.version&label=Paper&color=f29b1d)](https://papermc.io)
![Java 25](https://img.shields.io/badge/Java-25-f29b1d)
[![Downloads](https://img.shields.io/github/downloads/McPlayHDnet/ForceItemBattle/total?label=downloads&color=f29b1d)](https://github.com/McPlayHDnet/ForceItemBattle/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-f29b1d)](LICENSE)

[![Download](https://img.shields.io/badge/Download-latest-f29b1d?style=for-the-badge)](https://github.com/McPlayHDnet/ForceItemBattle/releases/latest)
[![Website](https://img.shields.io/badge/Website-forceitembattle.net-2b2d42?style=for-the-badge)](https://forceitembattle.net)
[![How to Play](https://img.shields.io/badge/Guide-How_to_Play-2b2d42?style=for-the-badge)](https://forceitembattle.net/how-to-play)
[![Discord](https://img.shields.io/badge/Discord-McPlayHD-5865F2?style=for-the-badge&logo=discord&logoColor=white)](http://mcplayhd.net/discord)

</div>

---

## The game

Every player gets a random item to find. Collect it and the next one appears straight away. When the timer runs out, whoever found the most items wins. Stuck on one? Spend a joker to skip it.

| Mode | How it plays |
| :-- | :-- |
| **ForceItemBattle** | The classic: everyone hunts their own items, most items wins. |
| **RunBattle** | One item for everybody at once. The first to collect it scores, then everyone races for the next. |
| **ForceChain** | You always see your next item too, so you can plan two moves ahead. |
| **MirrorBattle** | Everyone gets the same items in the same order, each at their own pace. |

## Features

- **Over 1,400 items** in a pool that unlocks Early, Mid and Late items as the round goes on, with optional Nether, End and Extreme items
- **Custom structures** across the world, from the worldgen datapack
- **Teams**, with invites, team chat and a shared backpack
- **Random events** during the round: Item Hunt, Point Hunt and the Special Trader
- **`/info`** shows the recipe or a short description for any item
- **Item icons** in the bossbar, tab list and chat, with the resource pack
- **Quality of life:** backpacks, shared positions with `/pos`, vote skips, a results ceremony and more, all switchable in an in-game settings menu ([every setting explained](https://forceitembattle.net/settings))

Stats, achievements, the collection book and leaderboards record through McPlayHD's stats service, so they only work on McPlayHD.net. Everything else works on any server.

## Play it

The easiest way is on **McPlayHD.net**: join the [Discord](http://mcplayhd.net/discord), link your Minecraft account and ask about FIB in a support ticket.

## Host it yourself

You need a **dedicated Paper server** running Java 25. The latest release needs the Paper version in the badge above; every release says which version it was built for. Use a server just for FIB: `/reset` deletes the main world.

1. Put the [latest plugin jar](https://github.com/McPlayHDnet/ForceItemBattle/releases/latest) in `plugins/`.
2. From the [latest fib-resources release](https://github.com/eltobit0/fib-resources/releases/latest), put `unicodeItems.json` and `FIB_Worldgen.zip` in `plugins/ForceItemBattle/`. The plugin loads the datapack from there on every start.
3. Set the resource pack in `server.properties`. [How to Play](https://forceitembattle.net/how-to-play) shows the exact lines to copy.
4. Set `restart-script` in `spigot.yml`, so `/reset` can restart the server by itself.
5. Start the server, run `/reset` for a fresh world, choose your options in `/settings`, then `/start 60 7` for a 60-minute round with 7 jokers each.

```
server.properties          resource-pack, resource-pack-sha1
spigot.yml                 restart-script
plugins/
├── ForceItemBattle-<version>.jar
└── ForceItemBattle/
    ├── unicodeItems.json
    └── FIB_Worldgen.zip
```

If something is missing, the server log says what right after startup.

## Commands

The most used ones. The [Commands page](https://forceitembattle.net/commands) has every command with examples.

| Players | | Operators | |
| :-- | :-- | :-- | :-- |
| `/info [item]` | Recipe or description of an item | `/start <minutes> <jokers>` | Start a round |
| `/infowiki` | Minecraft Wiki link for your item | `/settings` | Open the settings menu |
| `/bp` | Open your backpack | `/reset [biome]` | New world, new seed |
| `/pos [name]` | Save or list shared positions | `/pause` / `/resume` | Freeze and unfreeze the round |
| `/teams` | Invite, accept, leave | `/skip <player>` | Skip a player's item |
| `/voteskip` | Vote to skip the item (RunBattle) | `/stoptimer` | End the round now |
| `/shout <message>` | Talk to everyone in a team round | `/forceteam <team> <players>` | Put players in a team |
| `/spawn` / `/bed` | Teleport back | `/result` | Show the next result |

## Screenshots

<details>
<summary>Show screenshots</summary>

**Settings menu**

![Settings Menu](https://github.com/eltobit0/fib-website/assets/77849496/e8c586d1-908b-4a14-8bfe-2741758814a7)

**Presets**

![Preset Menu](https://github.com/eltobit0/fib-website/assets/77849496/7fdc1752-60db-471e-83f6-0b6d47de595d)

**Crafting recipes with `/info`**

![Crafting Recipe](https://github.com/eltobit0/fib-website/assets/77849496/bfadbcda-ee08-4fb3-a6fd-7eec51c4c6c1)

**Your item in the bossbar and chat**

![Bossbar](https://github.com/McPlayHDnet/ForceItemBattle/assets/77849496/13c7aa0d-57a4-41d3-929f-19f12baa0238)

![Chat](https://github.com/McPlayHDnet/ForceItemBattle/assets/77849496/dc5c6ca1-d8c5-4b44-a2b8-1c20367a9956)

**Item descriptions**

![Item Description](https://github.com/eltobit0/fib-website/assets/77849496/1b719e82-475a-4962-91e3-f9d719373be9)

**Saved positions**

![Pos](https://github.com/McPlayHDnet/ForceItemBattle/assets/77849496/3dbc3bf8-0f8d-4157-997a-dbd330712922)

</details>

## Credits

- **[threeseconds](https://github.com/realthreeseconds)**: core development
- **[eltobito](https://github.com/eltobit0)**: content, datapacks and resource packs
- **[stupxd](https://github.com/stupxd)**: bug fixing and quality
- **apppaa**: item descriptions
- **CH0RD**: structure design
- **[Owen1212055](https://github.com/Owen1212055/mc-assets)**: item renders for the resource pack
- **[McPlayHD](https://github.com/mcplayhd)**: server infrastructure

## License

ForceItemBattle is licensed under the [Apache License 2.0](LICENSE). You may use, change and share it, including in your own projects, as long as you keep the [NOTICE](NOTICE) file and mark the files you changed.

The license does not cover the ForceItemBattle and McPlayHD.net names or logos: a modified version may not present itself as the original or as an official McPlayHD.net release.
