# Development

- This project is separate from Crab Training Lab. Nothing here may change that repository or its Plugin Hub submission.
- Work happens on `dev/*` branches. `main` only gets versions that were tested in the game.
- New Plugin Hub plugins over about 200k tokens do not get reviewed, so keep this one small.
- Everything is client side. No automated input, no gameplay advantage, no data about other players leaves the computer. Your own data only leaves it after you press the join button.
- `./gradlew build` runs the tests. `./gradlew run` starts RuneLite with the plugin. On the test PC use `scripts/play-test.sh`, which reuses the existing test profile.

## Where things are

| File | Job |
| --- | --- |
| `BecomeCrabPlugin` | Listens to the game and passes it on |
| `CrabFight`, `BurrowClock` | One crab: damage and time left |
| `OldCounts` | Brings over totals from the Gemstone Crab and Gemstone Crab KC plugins, read only |
| `CrabRecords`, `CrabRun`, `CrabStyle` | What is saved per character |
| `CrabForm`, `CrabLook` | The forms, and which parts show |
| `CrabCostume` | Claw, helmet and full crab, by changing the player |
| `WelcomeShow` | The forms you flash through after your first crab |
| `CrabWalk` | The Gemstone Crab's walk, which the game does not have |
| `CrabPet`, `BigCrab`, `CrabModels`, `CrabMoves` | Crabs drawn by the plugin: the pets and the Gemstone Crab body. `CrabMoves` resizes each frame after it is posed, never before |
| `CrabCrowd` | Who gets which form, you and others on the board |
| `CrabBoard`, `Crabmate`, `BecomeCrabCard`, `BecomeCrabScore` | The live board and its messages |
| `CrabTalk`, `trash-talk.txt` | What the crab says |
| `CrabChats`, `crab-chats.txt` | Talks between you and all crabs, by crab count |
| `CrabSecret`, `PetColor` | Easter eggs and the pet colors they unlock |
| `CrabCousins` | The other crabs in the world, and when they talk |
| `CrabForm` | Also holds the story, one chapter per form |
| `FightBox`, `BoardBox`, `WayOutOverlay`, `CrabPanel` | What you see |

## Not proven in the game yet

- The new Gemstone Crab body and the bigger pets. The other forms were checked in the game with 0.2.0
- As a Gemstone Crab your real body is hidden, so others on the board who reach 10,000 crabs cannot be clicked on your screen
- Whether the crab's climbing animation is seen when you wait at the next spot, which starts the summoning
- The Gemstone Crab's walk on the real model. It was drawn with a stand-in crab, and guesses that the legs are at the sides
- Which dropped items of other players the game shows you, which the ground value depends on
- The live board between real players. So far it was tested with simulated clients
- Whether every hit is seen in a big crowd, which the damage share depends on
- Three RuneLite calls are marked for developer tools: `setTransformedNpcId` and `setIdlePoseAnimation` for the full crab, which NPC Morph on the Plugin Hub uses too, and `setAnimation` for the summoning and the dance, which Dance Party uses too. A reviewer could still object.

The pictures in `docs/images` are original pixel art, not game files.
