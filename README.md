# Tom's Applicable Energies (Forge 1.20.1)

A **Pattern Provider** for [Tom's Simple Storage](https://modrinth.com/mod/toms-storage). Write recipes into it, face it at a machine, and order crafted items straight from your storage terminal. No Applied Energistics needed.

This is the **Minecraft 1.20.1 / Forge** version, on the `1.20.1` branch. The NeoForge 1.21.1 version is on the [`1.21.1` branch](../../tree/1.21.1).

## How to set it up

1. Put a **Pattern Provider** on your Tom's Inventory Cable (or next to the Inventory Connector) and face it at a machine: on top of a furnace, or on a crafting table. It always faces the block you click when placing it (sneak if the machine opens a screen); the arrows on its sides point there.
2. Right-click it and write patterns: *Processing* (ingredients in, results out), *Crafting* (a crafting table recipe) or, with Create, *Mechanical* (a grid of up to 9x9, Create's largest recipe size, for a bigger grid of Mechanical Crafters). Left-click the mode button for the next mode, right-click for the one before; items stay where they fit.
3. Turn on **Pull** to take results back out of the machine, or send the machine's output into the provider.

Everything your providers can make shows up in Tom's Storage and Crafting Terminals. On 1.20.1 a terminal shows the storage of the Inventory Connector it faces, or of an Inventory Cable Connector on your cables that it faces.

## Features

- **Writing patterns:** click or drag a held item over cells. With **JEI** or **EMI**, drag items from their list onto cells, and their recipe button puts a whole recipe into the selected pattern (Crafting, Mechanical or Processing with amounts). The Mechanical editor shows the size of the crafter grid in front and greys out cells beyond it.
- **Pattern Provider:** a Tom's storage block that holds 9 patterns and fills the machine it faces straight from storage. Arrows on its sides point at that machine, and its back shows whether it processes (cog), crafts (grid) or both, in Tom's own style. Facing a crafting table it crafts on the spot. *Pull* takes results back out (results may also come back any other way, such as a chute into an Inventory Cable Connector: orders watch the storage for them); *Block* waits until the machine has used up the last batch. Patterns stay on the item when it is broken.
- **Ordering from the terminal:** craftable items are listed next to your stored items. Items you have none of are dimmed and marked *Craft*; click one to order it, or middle-click any craftable item to order more. The order screen shows what will be crafted, what is taken from storage and what is missing.
- **Chains:** if an ingredient is short and another pattern makes it, that pattern runs first, across machines.
- **Orders list:** the button left of the terminal shows every order with progress, its status and a cancel button.
- **Guide book:** the *Pattern Handbook* (Patchouli) explains the provider and Tom's Simple Storage from the start. Craft it from a book and a Pattern Provider, a Tom's terminal or an Inventory Cable Connector; that item stays in the crafting grid.

Server config `tomsapplicableenergies-server.toml`: request interval, batches per request, batches in flight, crafting depth, largest order and orders per network.

## With other mods

- **Create** 6.0.8 or later 6.0.x (optional): providers fill machines the way a Create packager unpacks, so they also fill basins and grids of mechanical crafters (3x3 with a Crafting pattern, up to 9x9 with a Mechanical pattern, for recipes such as the Crushing Wheel), and any machine Create add-ons register.
- **JEI** 15 or **EMI** 1.1 for Forge 1.20.1 (optional): drag items onto pattern cells and move recipes into patterns.
- **Tom's Creative Crafting** (optional): with both installed, Create factory gauges appear in the same terminal list and order screen, and patterns and gauges can use each other's results.

Other mods can add their own recipes through `dev.travelboy.tomsapplicableenergies.api.TaeApi` and a `SourceProvider`.

## Requirements

- Minecraft 1.20.1 with Forge 47
- Tom's Simple Storage 1.7 or later (for 1.20.1)
- [Patchouli](https://modrinth.com/mod/patchouli), for the guide book

## Building

You need Java 17 or newer. Gradle downloads a matching JDK automatically if none is installed.

```sh
./gradlew build
```

The mod jar is written to `build/libs/`. `./gradlew runClient` starts a development client with the mod (and Create, for testing).

`./gradlew runGameTestServer` runs the automated tests; add `-PnoCreate=true` to run them without Create.

In a development world, `/taeshowcase` builds a labelled demo at the world origin: Pattern Providers on one cable feeding a furnace, a crafting table, 3x3 mechanical crafters, a mixer and a 5x5 crafter grid for the Crushing Wheel.

## License

[MIT](LICENSE) © 2026 Travelboy22
