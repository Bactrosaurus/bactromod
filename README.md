# BactroMod

BactroMod is a client-side Fabric mod for visual clarity and quality-of-life tweaks. It injects all behavior changes through **Mixins**, which means there is no server-side component.

> ⚠️ **Warning**
>
> BactroMod is **only** officially distributed on [Modrinth](https://modrinth.com/mod/bactromod) (and built from source on [GitHub](https://github.com/Bactrosaurus/bactromod)). Any uploads on CurseForge or other third-party sites are unauthorized and may contain malicious code, do not download them.

## ✨ Features

| Feature                         | Description                                                                                           |
|---------------------------------|-------------------------------------------------------------------------------------------------------|
| 🌟 **Fullbright**               | Adjustable brightness boost ranging from vanilla lighting to full brightness.                         |
| 👁️ **Night vision cleanup**    | Suppresses the night vision effect.                                                                   |
| 🎃 **Pumpkin blur toggle**      | Disables the carved-pumpkin overlay blur.                                                             |
| 🔥 **Low fire**                 | Configurable first-person fire overlay offset.                                                        |
| 🛡️ **Low shield**              | Configurable first-person shield render offset.                                                       |
| 🗺️ **Boat map visibility**     | Keep filled maps visible while moving in boats.                                                       |
| 🌫️ **Fog controls**            | Toggle lava, powder snow, blindness, darkness, water, and atmospheric fog.                            |
| 📐 **Item scaling**             | Scale individual items in first-person view via a dedicated sub-screen with search.                   |
| 🌊 **Riptide + shield fix**     | Corrects shield rendering position during riptide use.                                                |
| 🎮 **No-OP gamemode switcher**  | Enables the debug gamemode-switch screen without OP-level checks.                                     |
| 🪅 **Totem overlay size**       | Scale down the Totem of Undying animation when a totem saves you.                                     |
| 🔭 **Spyglass overlay toggle**  | Hides the black vignette border while scoping with a spyglass.                                        |
| 👁️ **Elder Guardian overlay**  | Disables the Elder Guardian ghost animation when receiving Mining Fatigue.                            |

## ⚙️ Configuration

BactroMod settings can be changed in-game or edited directly in the config file.

| Method | Description |
| --- | --- |
| **ModMenu** *(preferred)* | Config entry inside ModMenu (if installed). |
| **Accessibility screen** *(fallback)* | Injected "BactroMod Settings" button in `AccessibilityOptionsScreen`. |
| **Config file** | `<gameDir>/config/bactromod.json` (JSON, editable by hand) |

## 📦 Installation

1. Install **Fabric Loader** and **Fabric API** for Minecraft.
2. Download the BactroMod `.jar` from [Modrinth](https://modrinth.com/mod/bactromod) and place it into your Minecraft `mods/` folder.
3. Launch Minecraft with the Fabric profile.

## 🛠️ Development

```bash
./gradlew build       # produces the mod jar in build/libs/
./gradlew runClient   # launches a dev Minecraft instance under run/
```

Use Java 25 or newer.

## 📸 Screenshots

![](https://i.imgur.com/CIdyeb7.png)

![](https://i.imgur.com/07NFlrz.png)
