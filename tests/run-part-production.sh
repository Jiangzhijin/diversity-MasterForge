#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
scratch="$(mktemp -d "${TMPDIR:-/tmp}/masterforge-part-production.XXXXXX")"
log="$scratch/run.log"
printf '%s\n' 'eula=true' > "$scratch/eula.txt"
printf '%s\n' 'server-ip=127.0.0.1' 'server-port=0' 'online-mode=false' \
  'view-distance=3' 'simulation-distance=3' 'generate-structures=false' 'level-type=minecraft:flat' \
  'generator-settings={"layers":[{"height":1,"block":"minecraft:bedrock"},{"height":2,"block":"minecraft:dirt"},{"height":1,"block":"minecraft:grass_block"}],"biome":"minecraft:plains"}' \
  > "$scratch/server.properties"
printf 'Test log: %s\n' "$log"
./gradlew runServer --offline --no-daemon -I tests/part-production.init.gradle \
  -Dmasterforge.smoke.dir="$scratch" > "$log" 2>&1 || { tail -75 "$log"; exit 1; }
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
