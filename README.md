# Everycraft

Old Minecraft versions in the browser, from rd-132211 to 1.16.5.

Give it a version and it downloads the original client jar, rewrites the bytecode so Java and LWJGL calls go to a web runtime, then compiles it to WebAssembly with TeaVM. You get one HTML file that works offline. There are no mappings and no patches for single versions.

- `tool/` the jar rewriter
- `runtime/` the parts of the JDK that TeaVM is missing, plus LWJGL 2 and 3
- `web/` WebGL2, input, sound, saves and networking

## Versions

179 main ones:

- Classic: rd-132211 to c0.30_01c
- Indev and Infdev: in-20091223-1459 to inf-20100630-1835
- Alpha 1.0.4 to 1.2.6
- Beta 1.0 to 1.8.1
- Release 1.0 to 1.16.5

The snapshots between them can be built too, but most of those have never been tried. April Fools is in there too: 2.0-red, 2.0-blue, 2.0-purple, 15w14a, 1.RV-Pre1, 3D Shareware v1.34 and 20w14infinite.

## Playing

Needs Chrome or Edge 137 or newer. Open the HTML file and click the game to grab the mouse.

- worlds are kept in the browser, per version
- `?name=Steve` on the end of the address sets the player name, and it's remembered

## Multiplayer

**LAN, 1.3 and up.** Press Open to LAN and the game says what port it's on. That number is the join code. Your friend goes to Multiplayer, Direct Connect and types just the number. Both of you need the same version.

It uses the public Eaglercraft relays to find each other, then the browsers talk directly. Anyone with the code can join and names aren't checked. The host has to keep the tab open. Eaglercraft itself can't join these worlds. To use other relays change `RELAYS` at the top of `web/net.js`, both players need the same list.

**Eaglercraft servers, 1.7 and up.** Type the address like `wss://example.com`. The server has to accept the version you're on, most are 1.8.

**1.5.2** joins servers that take Eaglercraft 1.5.2.

**Everything else** sends the normal protocol over the WebSocket, so it needs a server of that version behind a WebSocket to TCP proxy.

Normal Minecraft servers don't work since browsers can't open TCP connections. Servers that ask for a password before you're in don't work either, `/login` in chat is fine.

## Building

Needs JDK 21, nothing else.

```
java Build.java b1.7.3 1.8.9
java Build.java 1.8..1.12.2
java Build.java alpha
java Build.java all
```

`java Build.java nosound 1.16.5` leaves out every sound for a much smaller file. `full` instead keeps the long nether and underwater ambience, which is off by default because it's huge.

`classic`, `alpha` and `beta` build that whole group. `snapshots` builds the 483 snapshots, pre-releases and April Fools versions, and `list` prints every version there is. Files go in `build/`.

Old versions take under a minute. 1.13 and up take 3 to 7 minutes each and want 8GB of RAM or more. If you build more than one it does as many at once as your cores and RAM can handle.

`java Build.java refresh` puts the current `web/` files into everything already in `build/`, no compiling.

## Speed

New installs start on fast graphics and normal render distance, change it in Options. If the graphics chip can't keep up in a world the resolution drops by itself, down to half. `?scale=1` on the end of the address keeps it at full, `?scale=0.5` sets it yourself.

The three 2.0 versions need their jars, `2.0-red.jar`, `2.0-blue.jar` and `2.0-purple.jar`, in a folder called `extra/`. Without them they're skipped.

Mojang's own list has no Indev, 12w snapshots or b1.9 pre-releases and only one Infdev, so those jars come from the BetaCraft and Omniarchive archives and are checked against known checksums.

## Known problems

- a1.2.3 crashes when you make a world. The original did too, Mojang fixed it in a1.2.3_01

## Not done yet

- hosting worlds before 1.3, those versions have no LAN
- skins from Eaglercraft servers, everyone is Steve
- music, records and other languages are left out to keep the files small
- texture packs and worlds can't be imported from your computer
- TTF fonts in resource packs

## Credits

[TeaVM](https://teavm.org) does the compiling. The multiplayer protocol is from Eaglercraft by lax1dude and ayunami2000.

## Game files

No Minecraft code or assets are in this repo. They come from Mojang's servers when you build, so don't post the finished HTML files.

Not affiliated with Mojang or Microsoft.
