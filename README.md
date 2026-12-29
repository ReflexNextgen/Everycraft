# Everycraft

Old Minecraft browser versions (rd-132211 to 1.16.5).

Give it a version and it downloads the original client JAR, rewrites the bytecode so that the Java and LWJGL calls go to the web runtime, compiles it to WebAssembly via TeaVM and you end up with a single HTML file that works offline. There are no mappings and no patches for individual versions.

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

The ones between them can be constructed too, though the majority of those have never actually been attempted. April Fools is in there as well: 2.0-red, 2.0-blue, 2.0-purple, 15w14a, 1.RV-Pre1, 3D Shareware v1.34 and 20w14infinite.

## Playing

Needs Chrome or Edge 137 or newer. Open the HTML file and click the game to grab the mouse.

- worlds are kept in the browser, per version
- `?name=Steve` on the end of the address sets the player name, and it's remembered

## Multiplayer

**LAN 1.3 and up.** Press Open to LAN and the game will tell you what port it's on. That number is the join code. Your friend then goes to Multiplayer, Direct Connect and just types in that number. Both of you have to be running the same version.

They use the public Eaglercraft relays to find each other and then talk directly to each other. Anyone with the code can join and names aren't checked. The host has to keep the tab open. Eaglercraft itself can't join these worlds. To use other relays you'd change the RELAYS at the top of web/net.js and both players would have to have the same list.

* Eaglercraft servers (1.7 and up). Enter the address as `wss://example.com`. The server has to support the version you're on, most will be 1.8.

**1.5.2** joins servers that take Eaglercraft 1.5.2.

* Everything else just sends the normal protocol over the WebSocket so it requires a server of that version sitting behind a WebSocket to TCP proxy.

Standard Minecraft servers won't work as browsers can't open TCP connections. Servers that prompt for a password prior to you getting in won't work. /login in chat is fine though.

## Building

Needs JDK 21, nothing else.

```
java Build.java b1.7.3 1.8.9
java Build.java 1.8..1.12.2
java Build.java alpha
java Build.java all
```

`java Build.java nosound 1.16.5` omits every sound and results in a considerably smaller file. `full` on the other hand will retain the full nether and underwater ambience (which is off by default as it's massive).

`classic`, `alpha` and `beta` build make up that whole group. The `snapshots` build is the 483 snapshots, pre-releases and April Fools versions. `list` will print out every version. Files go into `build/`.

The older versions take under a minute. 1.13 and above take 3 to 7 minutes each and require 8GB of RAM or more. If you're building more than one it will build as many at once as your cores and RAM will allow.

`java Build.java refresh` takes the current web/ files and puts them into everything that's already in build/ (i.e. no compiling).

## Speed

New installs will start off on fast graphics and normal render distance (you can change that in Options). If the graphics card can't cope in a world it will drop the resolution down to half automatically. You can keep it at full with `?scale=1` on the end of the address, or set it yourself with `?scale=0.5`.

The three 2.0 versions require their jars (2.0-red.jar, 2.0-blue.jar and 2.0-purple.jar) to be in an 'extra/' folder. They'll be skipped if the jars aren't present.

Mojang's own list has nothing in it for Indev, the 12w snapshots or the b1.9 pre-releases and only one Infdev so those jars are pulled from the BetaCraft and Omniarchive archives and checked against known checksums.

## Known problems

- a1.2.3 crashes if you try to make a world. The original did too, Mojang fixed it in a1.2.3_01

## Not done yet

- hosting worlds before 1.3, those versions have no LAN
- skins from Eaglercraft servers, everyone is Steve
- music, records and other languages are left out to keep the files small
- texture packs and worlds can't be imported from your computer
- TTF fonts in resource packs

## Credits

[TeaVM](https://teavm.org) does the compiling. The multiplayer protocol is from Eaglercraft (lax1dude and ayunami2000).

## Game files

No Minecraft code or assets are in this repo. They come from Mojang's servers when you build, so don't post the finished HTML files.

Not affiliated with Mojang or Microsoft.
