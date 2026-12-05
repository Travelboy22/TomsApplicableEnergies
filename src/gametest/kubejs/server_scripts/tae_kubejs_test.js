// Test script for the Tom's Applicable Energies KubeJS integration (dev only, used by the kubeJsEventsAndSchema game test).
TAEEvents.orderPlaced(event => {
  if (event.amount == 13) event.cancel('No orders of 13, please')
})
TAEEvents.patternRun(event => {
  if (event.output.id == 'minecraft:iron_bars') event.cancel()
})
TAEEvents.orderFinished(event => {
  event.server.runCommandSilent('scoreboard objectives add tae_kjs dummy')
  event.server.runCommandSilent('scoreboard players add finished tae_kjs 1')
  console.info(`TAE test: order ${event.id} finished, ${event.delivered} x ${event.item.id}, orders now ${TAE.orders(event.server).length}`)
})
ServerEvents.recipes(event => {
  event.recipes.tomsapplicableenergies.crafting_shapeless_keep_catalyst(
    Item.of('patchouli:guide_book', '{"patchouli:book":"tomsapplicableenergies:pattern_handbook"}'),
    ['minecraft:paper', 'tomsapplicableenergies:pattern_provider'], 'tomsapplicableenergies:pattern_provider').id('kjs_test:paper_handbook')
})
