# AGENTS.md

## 1. Build and Test Commands

### Build
- **Compile and Package:**
  ```bash
  ./gradlew build
  ```
  This generates the plugin JAR file in `build/libs/`.

- **Clean Build:**
  ```bash
  ./gradlew clean build
  ```

- **Run Tests:**
  Currently, there are no unit tests implemented. If tests are added in `src/test/java`, run them with:
  ```bash
  ./gradlew test
  ```

- **Metadata Check:**
  To print plugin metadata (version, api-version, etc.):
  ```bash
  ./gradlew metadata
  ```

## 2. Code Style & Conventions

### Formatting
- **Indentation:** Use **4 spaces** for indentation. No tabs.
- **Braces:** Use K&R style (opening brace on the same line).
  ```java
  if (condition) {
      // ...
  } else {
      // ...
  }
  ```
- **Line Length:** Aim for 120 characters maximum, but readability takes precedence.
- **Imports:**
  - Order: Standard Java imports (`java.*`, `javax.*`), then Third-party (`org.bukkit.*`, `net.md_5.bungee.*`), then Project imports (`me.timwastaken.*`).
  - Avoid wildcard imports (`import java.util.*;`). Always list specific classes.

### Naming Conventions
- **Classes/Interfaces:** PascalCase (e.g., `GameManager`, `FightingPhase`).
- **Methods:** camelCase (e.g., `startGame`, `getArenaManager`).
- **Variables/Fields:** camelCase (e.g., `plugin`, `arenaManager`).
- **Constants:** UPPER_SNAKE_CASE (e.g., `PHASE_DURATION_SECONDS`).
- **Packages:** lowercase (e.g., `me.timwastaken.mobarmy.game`).

### Spigot API Specifics (1.21)
- **Chat & Messaging:**
  - Use standard Spigot/BungeeCord API (`net.md_5.bungee.api.ChatColor`, `TextComponent`).
  - **Action Bar:** Use `player.spigot().sendMessage(ChatMessageType.ACTION_BAR, component)`.
  - **Colors:** Use `ChatColor` enum (e.g., `ChatColor.RED`).
- **Entity Handling:**
  - **Serialization:** Use `Entity.createSnapshot()` (Bukkit 1.21 API) to capture entity state.
  - **Spawning:** Use `EntitySnapshot.createEntity(Location)`.
  - **Avoid NMS:** Do not use `net.minecraft.server` classes to ensure compatibility.
- **Configuration:**
  - Use `YamlConfiguration` for custom config files (e.g., arenas).
  - Main config is accessed via `plugin.getConfig()`.

### Error Handling & Nullability
- **Nullability:**
  - Use `Optional<T>` for return types that might be empty (e.g., `OptionalOnlinePlayer`).
  - Use `@NotNull` and `@Nullable` annotations where appropriate, especially in API-facing methods.
- **Exceptions:**
  - Create custom exceptions (e.g., `MobArmyException`) for game-specific errors.
  - Log unrecoverable errors using `plugin.getLogger().log(Level.SEVERE, ...)` rather than printing stack traces directly to stdout.

## 3. Project Structure

The project follows a modular structure under `me.timwastaken.mobarmy`:

- **`me.timwastaken.mobarmy`**: Main class (`MobArmy`) and entry point.
- **`me.timwastaken.mobarmy.game`**: Core game logic.
  - `GameManager`: Central controller, state machine.
  - `GameState`: Enum for game states (`WAITING`, `PHASE_1_KILLING`, etc.).
  - `ArenaSession`: Manages an individual player's fight in Phase 2.
- **`me.timwastaken.mobarmy.phases`**: Game phase implementations.
  - `GamePhase`: Abstract base class.
  - `KillingPhase`: Survival logic (Phase 1).
  - `FightingPhase`: Arena combat logic (Phase 2).
- **`me.timwastaken.mobarmy.arena`**: Arena management.
  - `Arena`: Data class for spawn points.
  - `ArenaManager`: Handles loading/saving arenas to `plugins/MobArmy/arenas/*.yml`.
- **`me.timwastaken.mobarmy.commands`**: Command handling (`MobArmyCommand`).
- **`me.timwastaken.mobarmy.common`**: Utilities (`OptionalOnlinePlayer`, `PluginResourceManager`).

## 4. Specific Rules

- **Git & Version Control:**
  - Do not commit `.gradle/`, `build/`, or local IDE files (`.idea/`).
  - Follow conventional commits if possible (e.g., `feat: add arena system`, `fix: resolving spawn issue`).
- **Dependencies:**
  - The project relies on `spigot-api` (1.21).
  - Do not add unnecessary libraries unless critical.
- **Testing:**
  - Always verify that the plugin builds (`./gradlew build`) before committing.
  - Since there are no automated tests, manual verification on a test server is required for logic changes.
