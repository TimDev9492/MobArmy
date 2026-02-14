# MobArmy - Minecraft Minigame

**MobArmy** is a two-phase Minecraft minigame where players build an army of mobs by killing them in survival mode, and then face off against the armies of other players in a gauntlet-style arena fight.

---

## 🎮 Gameplay Overview

### **Phase 1: The Killing Phase (Survival)**
*   **Goal:** Collect as many powerful mobs as possible.
*   **Mechanics:**
    *   The game starts by resetting the world (time set to 0, players healed and fed).
    *   Players have a set amount of time (default: 90 minutes) to play normal survival Minecraft.
    *   **Every mob you kill is "captured"** into your personal army. This includes its type, equipment, and variant (e.g., baby zombies, armored skeletons).
    *   A countdown timer is displayed in the Action Bar.

### **Phase 2: The Fighting Phase (Arena)**
*   **Goal:** Survive the armies collected by your opponents.
*   **Mechanics:**
    *   When the timer ends, all players are teleported to their assigned **Arena**.
    *   You will fight waves of mobs that were killed by **other players**.
    *   The waves spawn in a steady stream to prevent server lag.
    *   **Progression:** You fight one opponent's army at a time. Once you defeat Player A's army, you move on to Player B's army, and so on.
    *   **Victory:** The player who defeats all opposing armies wins!

---

## 🛠️ Setup & Commands

### **Prerequisites**
*   Server running **Spigot/Paper 1.21+**.

### **Commands**
All commands require the permission `mobarmy.admin`.

| Command | Description |
| :--- | :--- |
| `/mobarmy start [minutes]` | Starts the game. Default duration is 90 minutes. |
| `/mobarmy stop` | Forces the game to stop and resets state. |
| `/mobarmy setarena <id> player` | Sets the **Player Spawn** for Arena `<id>` at your current location. |
| `/mobarmy setarena <id> mob` | Sets the **Mob Spawn** for Arena `<id>` at your current location. |

### **Configuration**
Arenas are stored in individual files under `plugins/MobArmy/arenas/`.
You can configure game settings in `config.yml`:

```yaml
game:
  max-active-mobs: 20   # Maximum number of mobs allowed in an arena at once
  spawn-rate-ticks: 20  # Delay (in ticks) between spawning individual mobs
```

---

## 🚀 Installation

1.  Download the latest release JAR.
2.  Place it in your server's `plugins` folder.
3.  Restart the server.
4.  **Important:** Before starting a game, you must set up at least as many arenas as there are players!
    *   Use `/mobarmy setarena 1 player` and `/mobarmy setarena 1 mob`.
    *   Repeat for arena 2, 3, etc.

## 🏗️ Development

To build the project locally:
```bash
./gradlew build
```
The output JAR will be in `build/libs/`.
