# Minecraft Workspace Staging Directory

No Minecraft versions are preloaded or bundled in this workspace. All previously staged `1.21.4` version files, client/server JARs, libraries, asset index, and logging config have been removed.

## Directory Structure (Empty Until User Upload)
- `versions/` — User-imported Minecraft version folders (`<id>/<id>.json` and `<id>/<id>.jar`)
- `libraries/` — User-imported Minecraft library JARs
- `assets/indexes/` — User-imported asset index JSON files
- `assets/log_configs/` — User-imported Log4j2 configs
- `assets/objects/` — User-imported asset objects
- `runtime/` — Staging folder for external ARM64 OpenJDK runtime
- `natives/` — Staging folder for native `.so` libraries

On Android, **Miniten Launcher** starts with an empty Version List (`No Minecraft Versions Installed`) and imports versions strictly from user-selected `.json`, `.jar`, or `.zip` packages via **Version Manager → Upload Version**.
