# Minecraft Java Edition 1.21.4 Workspace Staging Directory

Official metadata, client/server JARs, logging configuration, and Android-compatible library JARs are fetched and SHA-1 verified strictly from official Mojang HTTPS servers via:

```bash
node scripts/download-minecraft-1.21.4.mjs
# Include all 4,041 audio/texture asset objects (~406 MB):
node scripts/download-minecraft-1.21.4.mjs --with-assets
```

## Directory Structure
- `versions/1.21.4/1.21.4.json` — Official Mojang version metadata (SHA-1 `a564ad80fc1a102f6a85be5e02489b972abc51f7`)
- `versions/1.21.4/1.21.4.jar` — Genuine Minecraft 1.21.4 client JAR (`28,335,587` bytes, SHA-1 `a7e5a6024bfd3cd614625aa05629adf760020304`)
- `server/minecraft_server.1.21.4.jar` — Official dedicated server JAR stored separately (`56,880,250` bytes, SHA-1 `4707d00eb834b446575d89a61a11b5d548d8c001`; never used as the game client)
- `assets/indexes/19.json` — Official asset index (`464,918` bytes, 4,041 unique objects / ~406.0 MB)
- `assets/log_configs/client-1.21.2.xml` — Official Log4j2 configuration (`1,073` bytes)
- `libraries/` — 61 Android-compatible library JARs (desktop-only `x86_64` natives excluded)
- `runtime/` & `natives/` — Staging folders for external ARM64 OpenJDK 21 and native `.so` libraries

> Binary artifacts under these folders are listed in `.gitignore` so copyrighted Mojang files are never committed to Git or pushed into public repositories. On Android, **Miniten Launcher** downloads everything directly into app-private storage via **Version Manager → Download 1.21.4**.
