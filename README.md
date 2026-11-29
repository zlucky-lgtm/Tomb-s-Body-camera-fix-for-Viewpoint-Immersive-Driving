# TombCarCameraFix (Project Zomboid B42)

Lightweight **ZombieBuddy** Java patch that eliminates first-person camera jitter inside vehicles when using **Tomb's Player Body** (or other custom body meshes) together with **Project Viewpoint** in Project Zomboid Build 42.

## Why this mod exists
In Build 42.22+, editing `.fbx` body skeletons in Blender breaks clothing compatibility and causes native ragdoll physics crashes (`PZBullet64.dll`). Instead of modifying any 3D models or animations, this patch stabilizes the local seated eye coordinates directly inside Viewpoint's camera pipeline.

## How it works
- Hooks `viewpoint.input.SeatedView.level(Frame)` on exit via `@Patch.OnExit`.
- Active **only** when the local player is inside a vehicle and FreeCam is off.
- Applies a small deadzone (`0.015f`) + exponential smoothing (`0.20f`) to `frame.eyeX`, `frame.eyeY`, `frame.eyeZ`, and `frame.eyeLean`.
- Resets immediately on seat switch, entering/exiting a vehicle, or large position jumps.
- Wrapped in a fail-safe `try/catch` so future Viewpoint updates will cleanly disable the patch instead of crashing a save.

## Transparency / Security (ZombieBuddy Approval)
The entire mod consists of a single class: [`src/tombcarfix/Patch_SeatedEyeFix.java`](src/tombcarfix/Patch_SeatedEyeFix.java).
- No network access
- No file I/O
- No native calls or reflection hacks

## Requirements
- Project Zomboid Build 42.22+
- [ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853)
- [Project Viewpoint](https://steamcommunity.com/sharedfiles/filedetails/?id=3809306528)

## Building from source (Java 25)
Requires JDK 25 and local copies of `ZombieBuddy.jar`, `Viewpoint.jar`, and Project Zomboid's game files:

```powershell
mkdir build -Force
javac --release 25 `
  -cp "path\to\ZombieBuddy.jar;path\to\Viewpoint.jar;path\to\ProjectZomboid;path\to\ProjectZomboid\projectzomboid.jar" `
  -d build `
  src\tombcarfix\Patch_SeatedEyeFix.java
jar cf TombCarCameraFix.jar -C build .
