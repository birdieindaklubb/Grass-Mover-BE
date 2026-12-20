# GrassMoverBE

A Fabric client mod for editing and previewing Bedrock foliage offsets in Minecraft Java 1.21.10.

Requires Java 21, Fabric Loader 0.17.3 or later, and Fabric API 0.138.4+1.21.10.

## Controls

| Input | Action |
| --- | --- |
| Right-click with an empty main hand | Move foliage one step toward the clicked face or locked direction. |
| Shift + right-click on grass with an empty main hand | Adjust the grass drop using a vertical direction. Use a horizontal direction to restore the automatic drop. |
| **G** | Cycle through the clicked face and the six axis directions. |
| **B** | Switch between manual edits and Bedrock offsets. |
| **O** | Export edits to a uniquely named text file. |
| **I** | Import the latest export for this world and dimension. |
| **L** | Reset this dimension's edits. |
| **P** | Reload settings from `config/manual-foliage-offsets.properties`. |

Use `/offset versionrange` to see the active preset. Press **Tab** after the command to browse versions in release order, or enter a range such as `/offset versionrange 1.7-1.9`. Older presets use Java's built-in Programmer Art where available. Some classic Bedrock textures differ.

## Build

Run `./gradlew build` on macOS or Linux, or `.\gradlew.bat build` on Windows. The mod JAR is in `build/libs`.

Controls inspired by [Polymetric's grassmover](https://github.com/polymetric/mcah-manualgrass).
