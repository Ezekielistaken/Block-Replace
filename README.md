# Block Replace (Fabric 1.21.1)

## In game
Press RIGHT SHIFT (rebind in Controls > "Block Replace") to open the menu:
type your TikTok username, press Connect to TikTok. The menu shows connection status,
how many chat messages arrived, and the last one. Needs Node.js (LTS) installed once from nodejs.org.
The first Connect downloads the TikTok library (about a minute).

## Test commands
/blockreplace chat Bob slime block | /blockreplace now | /blockreplace gift rose|hand heart|galaxy
/blockreplace pause | resume

## Add new gifts
GiftHandlers.java: reg("finger heart", (p, count, user) -> { ... });
