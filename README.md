# Block Replace (Fabric 1.21.1)

## Build
1. Generate a Fabric template at https://fabricmc.net/develop/template (Minecraft 1.21.1, package `com.blockreplace`, mod id `blockreplace`).
2. Delete the template's example source files, then copy this folder's `src/` over the template's `src/`.
3. `./gradlew build` -> jar is in `build/libs/` -> put it in your `mods` folder with Fabric API.

## Run with TikTok
1. Install Node 18+ once. In `tiktok-bridge/`: `npm install`
2. Load your single player world.
3. Go LIVE on TikTok, then: `node bridge.js yourtiktokname`

## Test without being live (in-game commands)
/blockreplace chat Bob diamond
/blockreplace chat Amy water
/blockreplace now            (skip the 10s wait)
/blockreplace gift rose | hand heart | galaxy
/blockreplace pause | resume

## Add new gifts
Open GiftHandlers.java and add one line in the static block:
    reg("finger heart", (p, count, user) -> { ... });
