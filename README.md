# Nova Client (Fabric mod, Minecraft 1.21 - 1.21.11)

Press **Right Shift** in game. 33 modules in 3 tabs (HUD / RENDER / UTILITY) + Skin Changer.
Keys (changeable in Controls): Zoom = C (hold), Freelook = Left Alt (hold), Waypoint add = B, clear = N.

## Build the jars (no installs)
1. Create a GitHub repository and upload everything in this folder.
2. Open the Actions tab -> "build". One job per Minecraft version runs.
3. When it ends, download the artifact **novaclient-ALL-jars** (one jar per version).
   A red X on one version means that version failed: open it and send the error text.

## Use
Launcher -> Settings -> "Open client folder", put the jars there.
Launch a Fabric 1.21.x profile: the launcher copies the matching jar (+ Fabric API) into the game.

## Notes
- Skin Changer is client side: only you see the skin.
- Hitbox module is not available on 1.21.9+ (Mojang rebuilt the debug system there).
- Zoom uses FOV 30. Server TPS is an estimate. Mixin-based modules (Freelook, No Hurt Cam, Low Fire,
  No Boss Bar, Crosshair) are set to "skip if this version changed" so they never crash the game.
