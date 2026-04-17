# hypixel-skyblock

Paper plugin foundation for a Skyblock-style game with profile data backed by MongoDB and Redis cache.

## Current scope

- Java 21 Maven project targeting Paper API
- Plugin bootstrap:
    - `SkyblockPlugin` with `onEnable`/`onDisable`
    - `plugin.yml` and `config.yml`
- Profile domain model:
    - `Account`
    - `Profile`
    - `ProfileMember`
    - `IslandState`
    - `EconomyLedgerEntry`
- Persistence stack:
    - Mongo repositories (`MongoAccountRepository`, `MongoProfileRepository`)
    - Redis cache decorators (`CachedAccountRepository`, `CachedProfileRepository`)
    - BSON mappers in `ProfileSerde`
- `ProfileService` with:
    - account creation/loading
    - profile creation and selection
    - basic co-op member invite flow
    - first-join profile bootstrap
- In-game profile command:
    - `/profile list`
    - `/profile info`
    - `/profile create <name> [normal|ironman|bingo]`
    - `/profile select <profile-id>`
    - `/profile rank [rank]`
- Profile progression modes:
    - `NORMAL`, `IRONMAN`, `BINGO`
    - mode-based restrictions for trade/AH/Bazaar
- Rank and slot limits:
    - account rank persisted in profile data
    - rank-based max profile slots enforced in `ProfileService`
- Island runtime:
    - `IslandWorldManager` loads profile islands on demand
    - idle island unload loop for memory control
    - `/profile select` now switches and teleports
    - combat-tag and switch cooldown guardrails
    - storage mode toggle: Bukkit worlds or SWM-backed slime worlds
- Unit tests for core profile service behavior

## Development

Run unit tests:

```bash
mvn test
```

Build plugin jar:

```bash
mvn clean package
```

Deploy `target/hypixel-skyblock-0.1.0-SNAPSHOT.jar` to your Paper server `plugins/` folder.
The non-shaded original is kept as `target/original-hypixel-skyblock-0.1.0-SNAPSHOT.jar`.

## Advanced Slime Paper mode

You can switch island storage to ASP by changing config:

```yaml
islands:
  storage-mode: "slime"
  asp-mongo-collection: "slime_worlds"
```

Requirements:

- Run an ASP-capable server and install the Slime World Plugin if you need its commands/features.
- Ensure ASP mongo loader classes are available on runtime classpath.
- Keep MongoDB reachable via `mongo.uri` and `mongo.database`.

If ASP API/loader setup fails, the plugin falls back to Bukkit world loading.
