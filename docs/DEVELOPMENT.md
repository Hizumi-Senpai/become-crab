# Development

- This project is separate from Crab Training Lab. Nothing here may change that repository or its Plugin Hub submission.
- Work happens on `dev/*` branches. `main` only gets versions that were tested in the game.
- New Plugin Hub plugins over about 200k tokens do not get reviewed, so keep this one small.
- Everything is client side. No automated input, no gameplay advantage, no data about other players leaves the computer.
- `./gradlew build` runs the tests. `./gradlew run` starts RuneLite with the plugin. On the test PC use `scripts/play-test.sh`, which reuses the existing test profile.

## Where things are

| File | Job |
| --- | --- |
| `BecomeCrabPlugin` | Listens to the game and passes it on |
| `CrabFight`, `BurrowClock` | One crab: damage and time left |
| `CrabRecords`, `CrabRun`, `CrabStyle` | What is saved per character |
| `CrabForm`, `CrabLook` | The forms, and which parts show |
| `CrabCostume`, `CrabPet` | Drawing the forms |
| `CrabTalk`, `trash-talk.txt` | What the crab says |
| `FightBox`, `WayOutOverlay`, `CrabPanel` | What you see |

## Not proven in the game yet

- How each form looks, how big the pets are, and whether hair or a beard shows through the helmet
- Whether every hit is seen in a big crowd, which the damage share depends on
- The full crab uses a RuneLite call marked for developer tools. NPC Morph on the Plugin Hub uses it too, but a reviewer could still object.
