# Industrial Foregoing 
[![Curse Forge](http://cf.way2muchnoise.eu/full_industrial-foregoing_downloads.svg?badge_style=for_the_badge)](https://minecraft.curseforge.com/projects/industrial-foregoing) 
[![Curse Forge](http://cf.way2muchnoise.eu/versions/industrial-foregoing.svg?badge_style=for_the_badge)](https://minecraft.curseforge.com/projects/industrial-foregoing)
[![Discord](https://img.shields.io/discord/102860784329052160.svg?style=for-the-badge&logo=discord)](https://discord.gg/4tPfwjn)
[![](https://img.shields.io/github/contributors/Buuz135/Industrial-Foregoing.svg?style=for-the-badge&logo=github)](https://github.com/Buuz135/Industrial-Foregoing/graphs/contributors)
[![](https://img.shields.io/github/issues/Buuz135/Industrial-Foregoing.svg?style=for-the-badge&logo=github)](https://github.com/Buuz135/Industrial-Foregoing/issues)
[![](https://img.shields.io/github/issues-pr/Buuz135/Industrial-Foregoing.svg?style=for-the-badge&logo=github)](https://github.com/Buuz135/Industrial-Foregoing/pulls)
[![](https://img.shields.io/github/forks/Buuz135/Industrial-Foregoing.svg?style=for-the-badge&logo=github)](https://github.com/Buuz135/Industrial-Foregoing/network/members)
[![](https://img.shields.io/github/stars/Buuz135/Industrial-Foregoing.svg?style=for-the-badge&logo=github)](https://github.com/Buuz135/Industrial-Foregoing/stargazers)
[![](https://img.shields.io/github/license/Buuz135/Industrial-Foregoing.svg?logo=github&style=for-the-badge)](https://github.com/Buuz135/Industrial-Foregoing/blob/master/LICENSE)

Automating the unautomatable

## Contact [![Discord](https://img.shields.io/discord/102860784329052160.svg?style=for-the-badge&logo=discord)](https://discord.gg/4tPfwjn)
Join my discord or follow me on twitter `@Buuz135mods`

## About
Textures by CyanideX and the Unity team: https://mods.curse.com/texture-packs/minecraft/222097-unity

## Standard Gradle commands

The same four commands exist in every port (run them from the repository root):

| Command | What it does |
|---|---|
| `./gradlew buildFabric` | Builds the release Fabric jar and copies it to `build/dist/fabric/` |
| `./gradlew buildForge` | Builds the release NeoForge jar and copies it to `build/dist/neoforge/` |
| `./gradlew nonUiTest` | Every test that needs no game window: the headless Fabric and NeoForge game tests and all `check` verifications (jar isolation check). JUnit XML reports go to `*/build/test-results/`. Run by CI on every build |
| `./gradlew uiTest` | The Fabric UI tests: opens the game window and runs the client game tests (`-PclientTests=models,machine` runs only some of them). Screenshots go to `fabric/runs/clientGametest/screenshots/` |

While `uiTest` runs, real keyboard and mouse input is ignored, the window doesn't take the focus when it opens and
never captures the mouse, and sound is off, so the PC can be used meanwhile. The test-only mixins doing this live in
the client game test mod (`fabric/src/clientGametest`) and are never part of the released jar.
