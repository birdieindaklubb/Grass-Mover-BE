# GrassMoverBE

Makes offsets in JE use the same offsets modern BE uses.

Heavily inspired by polymetric's grassmover mod https://github.com/polymetric/mcah-manualgrass

A standalone Fabric client mod for **Minecraft Java 1.21.10**. Install the mod with Fabric Loader 0.17.3 or later, Java 21, and [Fabric API 0.138.4+1.21.10].

## Controls

| Input | Action |
| --- | --- |
| Empty main hand + right-click | Move the targeted block one sample along its hitbox face. East is +X, south is +Z, and up is +Y. Holding Use leaves the edit at one step per press. |
| **G** | Cycle through clicked face, +X, +Y, +Z, −X, −Y, and −Z. A locked direction also works when a face is hard to reach. |
| Shift + empty main hand + right-click on grass | Use a vertical face or direction lock to change the additional mesh drop by one pixel. Use a horizontal face or direction lock to restore the position-based Bedrock drop. |
| **B** | Switch between the manual edits and the Bedrock Preview placement for the current coordinates. Editing resumes when you return to manual mode. |
| **L** | Reset the current dimension's edits. |
| **O** | Save the current dimension's edits to a new text file. The path appears in chat. |
| **I** | Replace the current edits with the latest export for the current world and dimension, or import an explicitly configured file. |
| **P** | Reload settings from `config/manual-foliage-offsets.properties` in the game instance. |

The keyboard shortcuts are rebindable under **GrassMoverBE**. They follow Polymetric's 1.16.5 [`mcah-manualgrass`](https://github.com/polymetric/mcah-manualgrass). Edits are kept during the current connection and can be restored from an export after reconnecting.

## Bedrock placement

- Untouched blocks start at index **7**, the lower of the two middle samples. Edits wrap at the ends of the grid. The normal horizontal grid has 16 samples from −0.25 to +0.25 blocks. Pointed dripstone has 16 samples from −0.125 to +0.125.
- Short grass, fern, short dry grass, and tall dry grass have 16 base Y samples from −0.2 to 0 blocks. Their models have a separate 0–3 pixel drop. The default manual drop is 1 pixel for every plant. Bedrock Preview mode and automatic drop mode use the coordinate-based Bedrock value.
- Flowers, bamboo, pointed dripstone, roots, the two-block plants, mangrove propagules, and coral use horizontal movement. The two halves of tall plants share one edit. Coral floor plants move their outline while their model stays centered. Coral floor fans move both. Seagrass and small dripleaf stay fixed with the Bedrock profiles.
- Selection and local collision use the Bedrock shapes for supported blocks. Bamboo and pointed dripstone also use the edited collision on Java's integrated single-player server. A separate multiplayer server still determines authoritative collision.