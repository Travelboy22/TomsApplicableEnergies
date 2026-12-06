# Tom's Applicable Energies (Forge 1.20.1)

A **Pattern Provider** for [Tom's Simple Storage](https://modrinth.com/mod/toms-storage). Write recipes into it, face it at a machine, and order crafted items straight from your storage terminal. No Applied Energistics needed.

This is the **Minecraft 1.20.1 / Forge** version, on the `1.20.1` branch. The NeoForge 1.21.1 version is on the [`1.21.1` branch](../../tree/1.21.1).

## How to set it up

1. Put a **Pattern Provider** on your Tom's Inventory Cable (or next to the Inventory Connector) and face it at a machine: on top of a furnace, or on a crafting table. It always faces the block you click when placing it (sneak if the machine opens a screen); the arrows on its sides point there.
2. Right-click it and write patterns: *Processing* (ingredients in, results out), *Crafting* (a crafting table recipe) or, with Create, *Mechanical* (a grid of up to 9x9, Create's largest recipe size, for a bigger grid of Mechanical Crafters). Left-click the mode button for the next mode, right-click for the one before; items stay where they fit.
3. Let the results come back into storage: turn on **Pull**, point the machine's output into the provider, or drop it into any Inventory Cable Connector of the storage with a chute.

Everything your providers can make shows up in Tom's Storage and Crafting Terminals, ready to order.

On 1.20.1 a terminal shows the storage of the Inventory Connector or Inventory Cable Connector it faces, as Tom's Simple Storage works there; a provider finds its storage along the Inventory Cables.

## The Pattern Provider

- A Tom's storage block that holds **9 patterns** and fills the machine it faces straight from storage, over the cables.
- The **arrows** on its sides point at that machine; the face touching the machine looks like Tom's Inventory Cable Connector.
- Its **back** shows what its patterns do: a cog for processing, a grid for crafting, both, or an empty frame.
- Facing a **crafting table** (any block in `tomsapplicableenergies:crafting_stations`, or any block built on the vanilla crafting table, such as TerraFirmaCraft's workbenches) a Crafting pattern crafts on the spot.
- **Pull** takes finished items back out of the machine. **Block** waits until the machine has used up the last batch before the next one.
- Patterns stay on the item when the block is broken.
- Recipe: planks, Inventory Cables, Inventory Cable Connectors and a crafting table (see `data/tomsapplicableenergies/recipes/pattern_provider.json`).

## Writing patterns

- **Processing:** up to 9 ingredients and 3 results, each with an amount.
- **Crafting:** a 3x3 crafting recipe; the result fills in by itself.
- **Mechanical** (Create): up to 9x9 for a grid of Mechanical Crafters, laid out from the top-left as seen from the front. The editor shows the size of the crafter grid in front and greys out cells beyond it.
- Click or drag a held item over cells; click with an empty hand or scroll to change amounts.
- With **JEI** or **EMI**: drag items from their list onto cells, and their recipe button puts a whole recipe into the selected pattern (Crafting, Mechanical or Processing with amounts).

## Ordering

- Craftable items are listed next to your stored items. Items you have none of are dimmed and marked *Craft*; click one to order it, or middle-click any craftable item to order more.
- The order screen shows what will be crafted, what is taken from storage and what is missing.
- If an ingredient is short and another pattern makes it, that pattern runs first, across machines.
- Results count however they reach the storage: orders watch the storage for them.
- The **Orders** button left of the terminal lists every order with progress, status (hover for the full text) and a cancel button.

## Guide book

The *Pattern Handbook* (Patchouli) explains the provider and Tom's Simple Storage from the start, with pictures of every setup. Craft it from a Book plus a Pattern Provider, a Tom's terminal or an Inventory Cable Connector; that item stays in the crafting grid.

## For modpack makers

### Config

`config/tomsapplicableenergies-server.toml` (per world, synced to clients):

| Option | Default | Range | What it does |
|---|---|---|---|
| `orders.requestInterval` | 20 | 5 to 1200 | Ticks between ingredient requests for one step of an order |
| `orders.maxBatchesPerRequest` | 8 | 1 to 64 | Most batches sent in one request (crafting patterns send one) |
| `orders.maxBatchesInFlight` | 16 | 1 to 256 | Most batches of one step on their way before their output arrives |
| `orders.maxCraftingDepth` | 16 | 1 to 64 | Levels of sub-components an order may make |
| `orders.maxOrderAmount` | 10000 | 1 to 1000000 | Largest amount ordered at once |
| `orders.maxOrdersPerNetwork` | 32 | 1 to 1000 | Most running orders per storage |
| `orders.keepFinishedTicks` | 6000 | 0 to 720000 | Ticks a finished or cancelled order stays in the list |
| `orders.storageWatchInterval` | 5 | 1 to 200 | Ticks between checks of a storage for returned results |
| `provider.pullInterval` | 10 | 1 to 200 | Ticks between pulls of finished items (Pull on) |
| `provider.defaultPull` | true | | Pull on for a newly placed provider |
| `provider.defaultBlocking` | false | | Block on for a newly placed provider |
| `provider.craftOnTheSpot` | true | | Crafting patterns craft on the spot at `crafting_stations` blocks |
| `provider.mechanicalPatterns` | true | | Allow Mechanical patterns (needs Create) |

`config/tomsapplicableenergies-client.toml`: `terminal.showCraftables` (true) and `terminal.showOrdersButton` (true).

### Data files

| File | What it is |
|---|---|
| `data/tomsapplicableenergies/tags/blocks/crafting_stations.json` | Block tag: blocks a provider crafts at on the spot. Default: `minecraft:crafting_table` and, if present, `#forge:workbench`. Blocks that extend the vanilla crafting table always count. |
| `data/tomsapplicableenergies/tags/items/guide_catalysts.json` | Item tag: items that craft the Pattern Handbook with a Book and stay in the grid. |
| `data/tomsapplicableenergies/recipes/pattern_provider.json` | The provider recipe. |
| `data/tomsapplicableenergies/recipes/pattern_handbook.json` | The handbook recipe, type `tomsapplicableenergies:crafting_shapeless_keep_catalyst` (`ingredients`, `catalyst`, `result`). |
| `data/tomsapplicableenergies/loot_tables/blocks/pattern_provider.json` | Drops the provider with its patterns. |
| `data/tomsapplicableenergies/advancements/` | The advancements that open the handbook's Ordering entries. |

### KubeJS (optional)

With KubeJS 2001.x (with Rhino and Architectury) installed, server scripts get:

- `TAEEvents.orderPlaced(event)`: before an order is accepted. `event.item`, `event.amount`, `event.player`, `event.playerName`, `event.server`. `event.cancel('reason')` refuses it with that message.
- `TAEEvents.orderFinished(event)` and `TAEEvents.orderCancelled(event)`: `event.id`, `event.item`, `event.amount`, `event.delivered`, `event.steps`, `event.player`, `event.server`.
- `TAEEvents.patternRun(event)`: before a provider fills its machine. `event.level`, `event.pos`, `event.output`, `event.mode` (processing, crafting or mechanical), `event.batches`. `event.cancel()` holds the provider back; it tries again later and the order shows that a script is holding it.
- `TAE.orders(server)`: every order as `{id, item, amount, delivered, player, state}`. `TAE.cancel(server, id)` cancels one.
- A recipe schema: `event.recipes.tomsapplicableenergies.crafting_shapeless_keep_catalyst(result, ingredients, catalyst)`.

```js
TAEEvents.patternRun(event => {
  // no smelting at night
  if (event.mode == 'processing' && !event.level.isDay()) event.cancel()
})
TAEEvents.orderFinished(event => {
  if (event.player) event.player.tell(`Your ${event.amount} ${event.item.hoverName.string} are ready`)
})
ServerEvents.recipes(event => {
  event.recipes.tomsapplicableenergies.crafting_shapeless_keep_catalyst(
    Item.of('patchouli:guide_book', '{"patchouli:book":"tomsapplicableenergies:pattern_handbook"}'),
    ['minecraft:book', 'minecraft:chest'], 'minecraft:chest')
})
```

### API

Other mods can add their own recipe sources to the order system through `dev.travelboy.tomsapplicableenergies.api.TaeApi` and a `SourceProvider` (Tom's Creative Crafting does this for Create factory gauges). The `apiJar` task builds a jar with only the API classes.

## Compatibility

- **Create** (optional): providers fill machines the way a Create packager unpacks, so they also fill basins and grids of Mechanical Crafters, and any machine Create add-ons register.
- **Tom's Creative Crafting** (optional): with both installed, Create factory gauges appear in the same terminal list and order screen, and patterns and gauges can use each other's results.
- **JEI** and **EMI** (optional): drag and drop and recipe transfer into patterns.

## Requirements

| | |
|---|---|
| Minecraft | 1.20.1 |
| Loader | Forge 47.4 (1.20.1) |
| [Tom's Simple Storage](https://modrinth.com/mod/toms-storage) | 1.7 or later |
| [Patchouli](https://modrinth.com/mod/patchouli) | required, for the guide book |
| [Create](https://modrinth.com/mod/create) | optional, 6.0.8 or later 6.0.x |
| Tom's Creative Crafting, JEI, EMI, KubeJS | optional |

## Building from source

Java 21 runs Gradle; the mod is compiled for Java 17 (Gradle fetches it).

```
./gradlew build
```

The jar is in `build/libs`. `./gradlew apiJar` builds the API-only jar, `./gradlew devJar` a jar with the dev showcase and tests. Dev runs: `./gradlew runClient` (add `-Pviewer=jei` or `-Pviewer=emi`); game tests: `./gradlew runGameTestServer` (add `-PnoCreate=true` to test without Create, `-Pkubejs=true` to test the KubeJS hooks with the script in `src/gametest/kubejs`). In a dev world `/taeshowcase` builds a labelled demo.

## Branches

- `1.21.1`: NeoForge 1.21.1
- `1.20.1`: Forge 1.20.1

## License

MIT. Made by Travelboy22.
