# Tom's Applicable Energies 1.0.1 (Minecraft 1.20.1 Forge)

## Fixed

- **Craftable items' tooltip read "Air" in the terminal.** Tom's Simple Storage 1.20.1 shows a terminal entry's tooltip with its stored count, and a craftable item with none stored is an empty stack on 1.20.1. The tooltip now names the item and shows the "Craftable: click to order" hint. 1.21.1 was not affected.

# Tom's Applicable Energies 1.0.0 (Minecraft 1.21.1 NeoForge and 1.20.1 Forge)

First release.

## Content

- **Pattern Provider** (`tomsapplicableenergies:pattern_provider`): 9 patterns; placed facing the block clicked; blockstate `facing` x `mode` (none, processing, crafting, mixed) with Tom's own textures plus 16 px overlays. Joins Tom's storage over Inventory Cables. Fills its target through Create's `UnpackingHandler` registry when Create is installed, otherwise through the target's item handler. Patterns are kept on the dropped item.
- **Pattern modes:** Processing (9 inputs, 3 outputs, amounts up to 999), Crafting (3x3, output from the crafting recipe), Mechanical (up to 9x9 cells laid out top-left, for a rectangular Mechanical Crafter group read through `ConnectedInput`). Mode switches keep cells by row and column.
- **Screens:** the provider screen, a Mechanical grid editor that shares the provider's container (paint with a held item), an order screen and an orders list in Tom's style. Long statuses end in "..." and show in full on hover. The progress bar sits just left of the count, so large counts never overlap it.
- **JEI and EMI** (optional): ghost-ingredient drag and drop onto cells and a universal recipe transfer (`PatternFill` packet): crafting recipes become Crafting patterns, `create:mechanical_crafting` recipes Mechanical patterns, anything else Processing with amounts.
- **Ordering:** craftables injected into Tom's terminals by mixin, order planning with sub-components, an order manager saved as world data. Arrivals are counted from the provider's own pulls and pushes and from a storage watch, so results returned through any Inventory Interface count once.
- **API** (`dev.travelboy.tomsapplicableenergies.api`): `TaeApi`, `SourceProvider`, `RecipeSource`, `StepKey`, `Stock`, `FireResult`, `ItemKey`. Tom's Creative Crafting uses it to add Create factory gauges. The `apiJar` task builds an API-only jar.
- **Pattern Handbook** (Patchouli) with in-game pictures; Ordering entries gated by advancements.

## Configuration

Server `tomsapplicableenergies-server.toml`:
- `[orders]` `requestInterval`, `maxBatchesPerRequest`, `maxBatchesInFlight`, `maxCraftingDepth`, `maxOrderAmount`, `maxOrdersPerNetwork`, `keepFinishedTicks`, `storageWatchInterval`.
- `[provider]` `pullInterval`, `defaultPull`, `defaultBlocking`, `craftOnTheSpot`, `mechanicalPatterns`.

Client `tomsapplicableenergies-client.toml`: `terminal.showCraftables`, `terminal.showOrdersButton`.

## Data

- Block tag `tomsapplicableenergies:crafting_stations` (default `minecraft:crafting_table`): Crafting patterns craft on the spot at these blocks. Any block extending `CraftingTableBlock` (for example TerraFirmaCraft's workbenches) also counts, and the tag optionally includes `#c:player_workstations/crafting_tables` (1.21.1) or `#forge:workbench` (1.20.1).
- Item tag `tomsapplicableenergies:guide_catalysts`, handbook recipe of type `tomsapplicableenergies:crafting_shapeless_keep_catalyst`, the provider recipe and loot table.

## KubeJS (optional, 2101.x on 1.21.1, 2001.x on 1.20.1)

- `TAEEvents.orderPlaced` (cancellable with a message), `TAEEvents.orderFinished`, `TAEEvents.orderCancelled`.
- `TAEEvents.patternRun` (cancellable): before a provider fills its machine; `event.level`, `event.pos`, `event.output`, `event.mode`, `event.batches`. A cancelled run waits and tries again.
- Binding `TAE`: `TAE.orders(server)`, `TAE.cancel(server, id)`.
- Recipe schema `tomsapplicableenergies:crafting_shapeless_keep_catalyst` (`result`, `ingredients`, `catalyst`).

## Version notes

- **1.20.1:** Tom's Simple Storage 1.20.1 has no Inventory Interface or cable network lookup. The provider walks the Inventory Cables to the Inventory Connector, a terminal sees the storage of the connector or cable connector it faces, and the provider recipe and texts use the Inventory Cable Connector. Mixins `TaeCableConnectorAccessor` and `TaeConnectorSkipMixin` (the latter stands in for the `inventory_connector_skip` tag that 1.20.1 lacks).
