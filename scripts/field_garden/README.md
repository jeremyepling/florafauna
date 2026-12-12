# FloraFauna Field Garden

Choose **Singleplayer → FloraFauna Field Garden** in a 26.1.2 playtest profile. The player starts in Creative under a copper and spruce pavilion at (0, 64, 5). The book on the left explains the garden. The button on the right opens a travel menu. If the chat scrolls away, run `/function garden:menu`. Use `/function garden:home` to return.

## Start here

1. Select Survival from the menu or use `/function garden:survival`. The garden starts with daylight and weather paused, natural spawning disabled and **Keep Inventory off**.
2. Break a Resonant Bloom on the left. Eat one pollen. Craft a Cocoon Chamber with the second pollen, one oak plank and one white wool from the left barrel. Place the chamber and choose Bind.
3. Take bone meal from the right barrel and use it on a Threadroot on the right. Pick up the extra root to unlock the machine recipes. The planted root stays in place.
4. Use the travel menu or follow a colored avenue. Each stop has a field guide. The return button is just outside the entrance. Use `/function garden:creative` to fly.

| Walk | Menu stops | Try this |
| --- | --- | --- |
| North, cyan | Husk recovery, Frenchie pen, Hammer, Tool actions | Stow everything before the recovery trial. If you already bound in the garden, follow the guide's reset instructions. Check 17 shards, boots and three offhand copper ingots after recovery. |
| East, orange | Mob transport, Mob barrier, Long route, Barrier pens | Pause the route with one cow captured. Rejoin and relink to the original output. Check the bond and count one cow. Sneak with a pickaxe to recover a configured barrier. |
| South, lime | Item intake, Mining pods, Anchor bench, Iron garden | Bring one diamond from Creative to the intake. At Mining pods, collect three stone drops and pack the pod in Survival. Place it over a hopper and check for three cobblestones. |
| West, purple | Creeper pen, Blaze pen, Enderman pen | Follow the books to set up each encounter. The kits include spawn eggs so the plots work with natural spawning off. |

Individual destinations also work by name, for example `/function garden:recovery`, `/function garden:transport` and `/function garden:pods`. The installed mod disables the development-only `/ffplot` command.

## Make a fresh edition

Use PowerShell 7 in the FloraFauna checkout, JDK 25 in JAVA_HOME, Python 3.11 or later and a configured NeoForge 26.1.2.130 server directory with its accepted EULA and libraries. The installed 26.1.2 NeoForge profile supplies the FloraFauna, Hammer and Frenchies jars. Supply `-Profile` for an alternate profile directory.

```powershell
./scripts/field_garden/New-FieldGarden.ps1 -Runtime 'C:/path/to/server' -Edition 2 -Install
```

The builder works on a private loopback server in the checkout's ignored `.tmp` directory. It creates flat terrain, places the shipped plot structures, and adds the pavilion, supplies, marked paths and travel functions. It restocks the recovery plot's two old stew slots with the current pollen. The export omits the construction function. On a second boot it checks the exported world, including the guide, recovery kit and all 15 marker trips plus the return home. These checks cover setup and navigation. The player trials above exercise the actual gameplay.

The script writes a new ZIP to the workspace's `builds/playtest-worlds` directory. Omit `-Install` for an archive only. Installation stages a closed save outside the saves list, then moves it into the selected profile. The workspace world-copy watcher can seed the other profile once. Later progress belongs to each copy. Use the next unused edition number for the next rebuild. The original development template and previously played worlds stay intact.

## Maintaining the course

Keep the original structure files as the source for the plots. Change `layout.py` for coordinates, navigation and the handbook, `garden.mcfunction` for the central garden and supplies, and `build_world.py` for checks after reopening. When adding a structure, give it an entrance and a book, add it to its walk, and exercise its supplies before publishing a new edition. Keep the intake separate from unrelated storage. Verify the packaged mods match the gameplay revision being tested.
