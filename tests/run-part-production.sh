#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
scratch="$(mktemp -d "${TMPDIR:-/tmp}/masterforge-part-production.XXXXXX")"
log="$scratch/run.log"
soak_rounds="${MF_SOAK_ROUNDS:-0}"
printf '%s\n' 'eula=true' > "$scratch/eula.txt"
printf '%s\n' 'server-ip=127.0.0.1' 'server-port=0' 'online-mode=false' \
  'view-distance=3' 'simulation-distance=3' 'pause-when-empty-seconds=0' 'generate-structures=false' 'level-type=minecraft:flat' \
  'generator-settings={"layers":[{"height":1,"block":"minecraft:bedrock"},{"height":2,"block":"minecraft:dirt"},{"height":1,"block":"minecraft:grass_block"}],"biome":"minecraft:plains"}' \
  > "$scratch/server.properties"
fixture="$scratch/world/datapacks/fuel-check"
mkdir -p "$fixture/data/masterforge_test/recipe" "$fixture/data/masterforge_test/masterforge/tool_material"
printf '%s\n' '{"pack":{"min_format":121,"max_format":121,"description":"Fuel regression fixture"}}' > "$fixture/pack.mcmeta"
printf '%s\n' '{"type":"masterforge:melting","ingredient":"minecraft:amethyst_shard","result":{"id":"masterforge:molten_iron","amount":144},"temperature":1800}' > "$fixture/data/masterforge_test/recipe/hot_melting.json"
printf '%s\n' '{"ingredient":"minecraft:nether_star","base":"iron","color":16777215,"head_durability":1000000,"speed":1,"attack":1,"handle_multiplier":100,"extra_durability":1000000,"armor":{"core_durability":100000,"core_multiplier":10,"plates_durability":100000,"trim_durability":100000}}' > "$fixture/data/masterforge_test/masterforge/tool_material/extreme_armor.json"
printf 'Test log: %s\n' "$log"
./gradlew runServer --offline --no-daemon -I tests/part-production.init.gradle \
  -Dmasterforge.smoke.dir="$scratch" -Dmasterforge.soak.rounds="$soak_rounds" > "$log" 2>&1 || { tail -75 "$log"; exit 1; }
rg 'RANGED_CHECK_PASSED' "$log"
rg 'GADGET_CHECK_PASSED' "$log"
rg 'RACK_CHECK_PASSED' "$log"
rg 'WOOD_TRANSPORT_CHECK_PASSED' "$log"
rg 'FANCY_FRAME_CHECK_PASSED' "$log"
rg 'BROWNSTONE_CHECK_PASSED' "$log"
rg 'SPAGHETTI_CHECK_PASSED' "$log"
rg 'SLIME_CHANNEL_CHECK_PASSED' "$log"
rg 'METAL_FORMS_CHECK_PASSED' "$log"
rg 'FORGE_BASES_CHECK_PASSED' "$log"
rg 'ADVANCED_TOOL_CHECK_PASSED' "$log"
rg 'MELEE_TOOLS_CHECK_PASSED' "$log"
rg 'FORGE_CHECK_PASSED' "$log"
rg "CRAFTING_STATION_CHECK_PASSED" "$log"
rg 'MODIFIER_CHECK_PASSED' "$log"
rg "SEARED_FURNACE_CHECK_PASSED" "$log"
rg "TINKER_TANK_CHECK_PASSED" "$log"
rg "FOUNDRY_ROUTE_CHECK_PASSED" "$log"
rg "MOLTEN_TRANSFER_CHECK_PASSED" "$log"
rg 'SEARED_GLASS_CHECK_PASSED' "$log"
rg 'SEARED_MASONRY_CHECK_PASSED' "$log"
rg 'NETHER_METALS_CHECK_PASSED' "$log"
rg "NONMETAL_CASTING_CHECK_PASSED" "$log"
rg 'CASTING_CHECK_PASSED' "$log"
rg "MAXIMUM_SMELTERY_CHECK_PASSED" "$log"
rg 'PART_PRODUCTION_CHECK_PASSED' "$log"

if [ "$soak_rounds" -gt 0 ]; then
  rg "FOUNDRY_SOAK_PASSED: $soak_rounds " "$log"
fi
