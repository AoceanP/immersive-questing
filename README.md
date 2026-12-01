# Immersive Questing

Finishing a quest is one of the best moments in the game. Immersive Questing makes it feel like one. Everything is drawn on your client only: nobody else sees it, and nothing changes how the game plays.

## What you'll see

![The quest complete ceremony at 0.35, 0.85 and 1.5 seconds](docs/ceremony.png)
![Bigger quests get a bigger ceremony: one quest point, Dragon Slayer, and the Quest cape](docs/ceremony-sizes.png)

*These previews are drawn outside the game with the plugin's own particle and pop code, on a simple stand-in scene. Rewards are shown as their item icon; in the game they're the real 3D item.*


- **The ceremony:** when the "Quest complete!" scroll opens, golden light swells around you, a ring spreads across the ground, sparkles and soft motes rise, and "Quest complete!" pops up over you, followed by the quest's name. Bigger quests get a bigger ceremony: a one-point quest gets a gentle glow, a five-point quest like Dragon Slayer a much bigger burst, and earning every quest point (the Quest cape) the biggest of all.
- **Rewards fly to you:** reward items float down out of the light, one after another, spinning into your hands with a "+1" pop for each.
- **XP pops:** quest XP rises over you, such as "+1,350 Cooking XP".
- **Milestone messages:** a short chat message when you reach a quest point milestone:
  - 32 quest points: the Champions' Guild and Dragon Slayer I open up
  - 55 quest points: you can start Heroes' Quest
  - 107 quest points: you can start Legends' Quest
  - every 50 quest points
  - every quest point there is, with a nudge to claim your Quest cape

## How rewards work

**Items.** Anything that lands in your inventory within 3 game ticks of the "Quest complete!" scroll (about 1.8 seconds either side) counts as a reward:

- It appears about head height above you, spread around a small ring so rewards don't stack on each other.
- A few gold glints sparkle where it appears.
- It floats down to your hands in a gentle arc over 0.8 seconds, spinning, growing in at the start and shrinking into your pack at the end.
- Rewards come down one after another, 0.15 seconds apart.
- As each one appears, a pop with its icon rises, such as "+500 Coins".
- At most 6 fly per quest, so a big reward never fills the screen. Anything past that simply appears as normal.

**XP.** Any XP gained within those same 3 ticks rises over you as a pop, such as "+1,350 Cooking XP":

- XP pops rise just after "Quest complete!" and the quest's name, each in its own row so nothing overlaps.
- Each skill gets its own pop, up to 4 per quest.
- The game's own XP drops still show as normal.
- Many quests give XP later through lamps or books. That XP comes after the ceremony, so it keeps just the game's normal XP drop.

## Sidebar panel

- **Effect size slider:** make every effect smaller or bigger, from 25% to 300%.
- **Preview ceremony:** plays the whole ceremony where you stand, with a sample quest name and reward, so you can see it without finishing a quest.
- **Report bug** and **Suggest:** open a new GitHub issue. Bug reports come with the plugin version and a couple of questions filled in.

## Settings

- **Quest complete ceremony** (on)
- **Rewards fly to you** (on)
- **XP pops** (on)
- **Milestone messages** (on)
- **Ground rings** (on): turn off to hide the ring on the ground
- **Sidebar panel** (on)
- **Effect size:** 25% to 300% (100% by default), also a slider in the sidebar panel
- **Scale with the quest** (on)

## Fair play

Immersive Questing only reacts to things the game already showed you: the quest complete scroll, its chat message, the items and XP you got, and your quest points. It doesn't guide you through quests, doesn't change your character, other players or NPCs, and doesn't automate anything.

## Feedback

Use the **Report bug** or **Suggest** buttons in the panel, or open an issue on GitHub.
