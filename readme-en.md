# Limea • Slime Idol

[日本語](README.md) | [English](README.en.md)

A **Minecraft Forge 1.20.1** boss mod featuring **Limea, the Slime Idol** — a three-act live-show boss encounter (Opening → Fever → Encore) with playable boss skills, survival-brewable custom potions, a dedicated Creative tab, and a custom 5-minute original idol battle theme.

## Requirements

| Dependency | Required Version |
| :--- | :--- |
| Minecraft | `1.20.1` |
| Minecraft Forge | `47.2.0+` (`[47.2.0, 48)`) |
| GeckoLib | `4.4.9+` (`[4.4.9, 5)`) |

## Installation

1. Install **Minecraft 1.20.1** with **Forge 47.2.0+** and **GeckoLib 4.4.9+**.
2. Download `Limea-1.20.1-1.0.0.jar` from Releases and place it in your `.minecraft/mods` folder.
3. Launch the game. All mod items, potions, tipped arrows, and the spawn egg are grouped under the dedicated **Limea, the Slime Idol** Creative tab.

## Features

### 1. Boss Encounter: Limea, the Slime Idol (`limea:slime_idol`)

* **Stats**: `2500` HP / `20` Armor / `10` Armor Toughness / `16` Attack Damage / `1.0` Knockback Resistance / `250` XP
* **Three-Act Live Show**:
  1. **Opening**: Attacks with Heart & Note Barrage, Bounce Shockwave, Purupuru Shout, and Fan Slime summons.
  2. **Fever (≤ 50% HP, permanent once triggered)**: Unlocks Slime Prison, Spotlight Drop, and Giant Slime summons. Once entered, the phase does not revert even if Limea regenerates HP.
  3. **Encore**: Revives on first lethal hit for a high-intensity final act.
* **Unique Mechanics**:
  * **Charm (`limea:charm`) & Sticky (`limea:sticky`)**: Signature boss debuffs; charmed targets trigger Limea's hug attack.
  * **Minion Cap**: Active summoned minions (Fan Slimes / Giant Slimes) are capped at **100** to keep performance stable.
  * **Original Battle BGM**: Includes a custom 5-minute idol-style battle soundtrack.

### 2. Boss Drops & Special Items

Defeating Limea drops the following rewards:

| Item | ID | Description |
| :--- | :--- | :--- |
| **Limea's Live Mic** | `limea:live_mic` | **Right-click** to cast the selected skill; **Sneak + Right-click** to cycle through 5 skills |
| **Encore Jewel** | `limea:encore_jewel` | Cleanses Charm and Sticky, grants Regeneration III for 9s (30s cooldown) |
| **Slimeball** | `minecraft:slime_ball` | Drops 32 |

#### Limea's Live Mic Skills

| \# | Skill | Effect | Cooldown |
| :---: | :--- | :--- | :--- |
| 1 | **Heart & Note Barrage** | Fires a 5-projectile fan of heart and note slimes | 1.5s |
| 2 | **Purupuru Shout** | Launches 3 piercing sonic rings forward | 2.5s |
| 3 | **Bounce Shockwave** | Releases an expanding shockwave around the user | 3.0s |
| 4 | **Spotlight Drop** | Calls down 5 spotlight strikes in front of the user | 5.0s |
| 5 | **Summon Fan Slime** | Summons an allied Fan Slime (respects the 100-minion cap) | 8.0s |

### 3. Custom Potions & Brewing Recipes

All custom potions can be brewed in Survival Mode (3-minute duration). Recipes work with Normal, Splash, and Lingering bottles, and standard Gunpowder / Dragon's Breath conversions apply.

#### Attack Amplification (`limea:attack_amp`)

Multiplies outgoing damage by 2× / 4× / 8× depending on level.

| Potion | Multiplier | Brewing Recipe (Base + Ingredient) |
| :--- | :---: | :--- |
| Attack Amplification I | 2× | Awkward Potion + **Emerald** |
| Attack Amplification II | 4× | Attack Amplification I + **Glowstone Dust** |
| Attack Amplification III | 8× | Attack Amplification II + **Glowstone Dust** |

#### Slime Armor (`limea:slime_armor`)

Reduces incoming damage by 80% multiplicatively per level while emitting slime gel particles around the wearer.

| Potion | Damage Reduction (Taken) | Brewing Recipe (Base + Ingredient) |
| :--- | :---: | :--- |
| Slime Armor I | 80% (20% taken) | Awkward Potion + **Slimeball** |
| Slime Armor II | 96% (4% taken) | Slime Armor I + **Glowstone Dust** |
| Slime Armor III | 99.2% (0.8% taken) | Slime Armor II + **Glowstone Dust** |

## Commands

```mcfunction
# Summon Limea
/summon limea:slime_idol

# Give special items
/give @p limea:live_mic
/give @p limea:encore_jewel
/give @p limea:slime_idol_spawn_egg
```

## License

All Rights Reserved