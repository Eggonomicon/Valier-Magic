# Where the Embers school's assets come from

Every texture, model, sound and the English names and Codex text below are copied from **Embers Rekindled** (https://github.com/DaedalusGame/EmbersRekindled, branch `rekindled`, commit `a2437713ea29ee9ca76b3e14f6e67f8e8862ccaa`), which is MIT licensed (code and assets alike). Embers was created by Elucent; Embers Rekindled is by BordListian and contributors. The licence texts are in `LICENSE-EMBERS.txt`, shipped in the jar.

Changes: files moved under `embers/` folders of `assets/valiermagic/`, model texture names rewritten for Minecraft 1.7.10, textures from other folders moved under `textures/blocks/embers/<folder>/`, sounds.json converted to the 1.7.10 format (`src/main/sounds/embers.json`, events renamed `embers.<event>`), lang keys renamed to `valiermagic` (`src/main/lang/embers.lang`). Nothing else is changed. Regenerate with `python -I tools/import_embers.py <upstream assets/embers> a2437713ea29ee9ca76b3e14f6e67f8e8862ccaa`.

| File in `assets/valiermagic/` | Upstream `assets/embers/` | SHA-256 |
|---|---|---|
| `textures/blocks/embers/block_caminite_brick.png` | `textures/blocks/block_caminite_brick.png` | `b2d30c2ebeef6b97` |
| `textures/blocks/embers/plates.png` | `textures/blocks/plates.png` | `5b9711f86a1c173c` |
| `models/block/embers/ember_bore_center.json` | `models/block/ember_bore_center.json (texture names rewritten)` | `07c1603476e6fba0` |
| `models/block/embers/mech_edge_straight.json` | `models/block/mech_edge_straight.json (texture names rewritten)` | `04863b12761492cc` |
| `models/block/embers/mech_edge_corner.json` | `models/block/mech_edge_corner.json (texture names rewritten)` | `d5b848401b0003cd` |
| `textures/blocks/embers/crystal_activator.png` | `textures/blocks/crystal_activator.png` | `b01781c5a82264e6` |
| `textures/blocks/embers/deep_line_plate.png` | `textures/blocks/deep_line_plate.png` | `0d043c452a7e110d` |
| `textures/blocks/embers/copper_cage_tex.png` | `textures/blocks/copper_cage_tex.png` | `74e76a0c659047bb` |
| `models/block/embers/activator_top.json` | `models/block/activator_top.json (texture names rewritten)` | `74f12af7266f298a` |
| `textures/blocks/embers/machine_accessor_top.png` | `textures/blocks/machine_accessor_top.png` | `2f9033944deaaf81` |
| `textures/blocks/embers/activator_base_siding.png` | `textures/blocks/activator_base_siding.png` | `d44da52324c72266` |
| `models/block/embers/activator_bottom.json` | `models/block/activator_bottom.json (texture names rewritten)` | `7e3b88d5d39c94bb` |
| `textures/blocks/embers/puff_plating.png` | `textures/blocks/puff_plating.png` | `4876578bc606f55e` |
| `textures/blocks/embers/puff_tex.png` | `textures/blocks/puff_tex.png` | `428ac6eefa7b8d0a` |
| `models/block/embers/ember_emitter.json` | `models/block/ember_emitter.json (texture names rewritten)` | `e78dc9d884800763` |
| `models/block/embers/ember_receiver.json` | `models/block/ember_receiver.json (texture names rewritten)` | `ef662f5122acc4fa` |
| `textures/blocks/embers/copper_column_side.png` | `textures/blocks/copper_column_side.png` | `632fe048a1ae67f2` |
| `textures/blocks/embers/copper_column_top.png` | `textures/blocks/copper_column_top.png` | `c8c7fcb7205b0037` |
| `textures/blocks/embers/deep_line_parts.png` | `textures/blocks/deep_line_parts.png` | `28c566aa3c5d20a9` |
| `textures/blocks/embers/copper_pipe_tex.png` | `textures/blocks/copper_pipe_tex.png` | `a696a45b97f1bf68` |
| `models/block/embers/copper_cell.json` | `models/block/copper_cell.json (texture names rewritten)` | `7af6ad7af7298a66` |
| `textures/blocks/embers/ember_gauge.png` | `textures/blocks/ember_gauge.png` | `dbb8cdcade226801` |
| `models/block/embers/ember_dial.json` | `models/block/gauge.json (texture names rewritten)` | `fec61c4433f6e874` |
| `textures/blocks/embers/furnace_bottom.png` | `textures/blocks/furnace_bottom.png` | `414edd42b5802bfe` |
| `textures/blocks/embers/tank_wall.png` | `textures/blocks/tank_wall.png` | `f0d8223b78b2d2ee` |
| `textures/blocks/embers/furnace_plate.png` | `textures/blocks/furnace_plate.png` | `0e2ebb1235c10764` |
| `models/block/embers/melter_bottom.json` | `models/block/tile_furnace_bottom.json (texture names rewritten)` | `b783ccf4e99d2608` |
| `textures/blocks/embers/furnace_bar.png` | `textures/blocks/furnace_bar.png` | `57a364d18f11f02e` |
| `textures/blocks/embers/tank_wall_valves.png` | `textures/blocks/tank_wall_valves.png` | `e2a60c8c9cf27e26` |
| `models/block/embers/melter_top.json` | `models/block/tile_furnace_top.json (texture names rewritten)` | `40f3841d7226d6b2` |
| `textures/blocks/embers/stamp_motor.png` | `textures/blocks/stamp_motor.png` | `6f8a544a87b3847a` |
| `textures/blocks/embers/stamp_side.png` | `textures/blocks/stamp_side.png` | `4f6039b147b90510` |
| `models/block/embers/stamper.json` | `models/block/stamper_top.json (texture names rewritten)` | `03f17d89ab8aa564` |
| `textures/blocks/embers/stamp_base_parts.png` | `textures/blocks/stamp_base_parts.png` | `600b6adb004d367e` |
| `models/block/embers/stamp_base.json` | `models/block/stamper_bottom.json (texture names rewritten)` | `12888dc98dedda45` |
| `textures/blocks/embers/brick_nozzle.png` | `textures/blocks/brick_nozzle.png` | `147487c424e04f1d` |
| `textures/blocks/embers/silver_plating.png` | `textures/blocks/silver_plating.png` | `566b51c9e216837b` |
| `models/block/embers/mixer_bottom.json` | `models/block/mixer_base.json (texture names rewritten)` | `5e466a5eb0b0ba22` |
| `models/block/embers/mixer_top.json` | `models/block/mixer_top.json (texture names rewritten)` | `0a564d6088af6690` |
| `textures/blocks/embers/chute_texture.png` | `textures/blocks/chute_texture.png` | `48434f969f0d8ee8` |
| `textures/blocks/embers/chute_bottom.png` | `textures/blocks/chute_bottom.png` | `6783c8f1f82605c3` |
| `models/block/embers/bin.json` | `models/block/bin.json (texture names rewritten)` | `064373d0e6391e81` |
| `textures/blocks/embers/pipe_tex.png` | `textures/blocks/pipe_tex.png` | `ccab235704aabed3` |
| `models/block/embers/mech_core.json` | `models/block/mech_core.json (texture names rewritten)` | `38b9622170d4f05b` |
| `textures/blocks/embers/archaic_edge.png` | `textures/blocks/archaic_edge.png` | `c34cfab29150a886` |
| `textures/blocks/embers/archaic_tile.png` | `textures/blocks/archaic_tile.png` | `6e80020668c74641` |
| `textures/blocks/embers/mnemonic_off.png` | `textures/blocks/mnemonic_off.png` | `47df2e78c78c06b5` |
| `models/block/embers/archaic_edge.json` | `models/block/archaic_edge_straight.json (texture names rewritten)` | `03123a0f9da4827b` |
| `textures/blocks/embers/stirling_top.png` | `textures/blocks/stirling_top.png` | `58dad116b8a6695d` |
| `textures/blocks/embers/stirling_side.png` | `textures/blocks/stirling_side.png` | `2d4e75110af86e76` |
| `models/block/embers/ember_dynamo.json` | `models/block/stirling.json (texture names rewritten)` | `783fa09483f6cd3f` |
| `textures/blocks/embers/dawn_stone_rim.png` | `textures/blocks/dawn_stone_rim.png` | `3c3c886f101e3c8c` |
| `models/block/embers/ember_kindler.json` | `models/block/charger.json (texture names rewritten)` | `2245879c5b961101` |
| `textures/blocks/embers/crystal_grower.png` | `textures/blocks/crystal_grower.png` | `987ab1c62cc5d74b` |
| `models/block/embers/starfire_hearth.json` | `models/block/crystal_grower.json (texture names rewritten)` | `e28c34dcdc3dbb7d` |
| `textures/blocks/embers/beam_splitter_center.png` | `textures/blocks/beam_splitter_center.png` | `1278d8bf57e1085c` |
| `textures/blocks/embers/beam_splitter_plates.png` | `textures/blocks/beam_splitter_plates.png` | `74642b4eb90cbc9e` |
| `models/block/embers/ember_prism.json` | `models/block/beam_splitter_up.json (texture names rewritten)` | `b6c96ced95a6c960` |
| `textures/blocks/embers/dawnstone_side.png` | `textures/blocks/dawnstone_side.png` | `3d8095a38b3837d7` |
| `textures/blocks/embers/dawnstone_crafting.png` | `textures/blocks/dawnstone_crafting.png` | `d7db73682568a431` |
| `models/block/embers/socketing_table.json` | `models/block/alchemy_tablet.json (texture names rewritten)` | `d13f3e7f5d07a63d` |
| `textures/blocks/embers/auto_hammer.png` | `textures/blocks/auto_hammer.png` | `5845c6911da9e915` |
| `textures/blocks/embers/copper_coil_top.png` | `textures/blocks/copper_coil_top.png` | `ee36327294de1d60` |
| `models/block/embers/rune_scribe.json` | `models/block/auto_hammer.json (texture names rewritten)` | `ae66ba2da07751b4` |
| `textures/blocks/embers/anvil_sides.png` | `textures/blocks/anvil_sides.png` | `a3b3a9f4b2287ca0` |
| `textures/blocks/embers/anvil_top.png` | `textures/blocks/anvil_top.png` | `7a6b4116dee7fc3c` |
| `models/block/embers/dawnstone_anvil.json` | `models/block/dawnstone_anvil.json (texture names rewritten)` | `c9d5207fd1cdef8f` |
| `textures/blocks/embers/reaction_chamber_top.png` | `textures/blocks/reaction_chamber_top.png` | `ec3717e552424a5b` |
| `textures/blocks/embers/reaction_chamber_side.png` | `textures/blocks/reaction_chamber_side.png` | `29e7568365da7f31` |
| `models/block/embers/starforge.json` | `models/block/reaction_chamber.json (texture names rewritten)` | `4c5126e97811a841` |
| `models/block/embers/heat_coil.json` | `models/block/heat_coil.json (texture names rewritten)` | `07c1603476e6fba0` |
| `textures/blocks/embers/inferno_forge_solid.png` | `textures/blocks/inferno_forge_solid.png` | `8171c9cd129b364d` |
| `textures/blocks/embers/copper_coil_side.png` | `textures/blocks/copper_coil_side.png` | `c1c5444069c2f01b` |
| `models/block/embers/inferno_forge.json` | `models/block/inferno_forge.json (texture names rewritten)` | `8d39014a9a88927f` |
| `textures/blocks/embers/inferno_forge_edge_top.png` | `textures/blocks/inferno_forge_edge_top.png` | `bd6e08efe2e799f6` |
| `models/block/embers/inferno_edge_straight.json` | `models/block/inferno_forge_edge.json (texture names rewritten)` | `c0ffeeda61af0da1` |
| `textures/blocks/embers/inferno_forge_edge_front.png` | `textures/blocks/inferno_forge_edge_front.png` | `207ab4a5186f84b8` |
| `textures/blocks/embers/dawnstone_vent.png` | `textures/blocks/dawnstone_vent.png` | `e82afc29b444bb12` |
| `models/block/embers/inferno_edge_corner.json` | `models/block/inferno_forge_corner_top.json (texture names rewritten)` | `93baebc590e3f94c` |
| `models/block/embers/ember_relay.json` | `models/block/ember_relay.json (texture names rewritten)` | `d1c07de43484f187` |
| `models/block/embers/beam_splitter.json` | `models/block/beam_splitter_down.json (texture names rewritten)` | `72c4b166f7a06acd` |
| `textures/blocks/embers/siphon.png` | `textures/blocks/siphon.png` | `30efa27ae8577931` |
| `models/block/embers/ember_siphon.json` | `models/block/ember_siphon.json (texture names rewritten)` | `f3948180c0df252d` |
| `textures/blocks/embers/geologic_seperator_parts.png` | `textures/blocks/geologic_seperator_parts.png` | `74d361e8b147548c` |
| `models/block/embers/geo_separator.json` | `models/block/geo_separator.json (texture names rewritten)` | `fa005cb3367be70d` |
| `textures/blocks/embers/ashen_brick.png` | `textures/blocks/ashen_brick.png` | `c1acd9c34ce12c3b` |
| `textures/blocks/embers/tablet_parts.png` | `textures/blocks/tablet_parts.png` | `24e108011c9e2c49` |
| `models/block/embers/exchange_tablet.json` | `models/block/alchemy_tablet.json (texture names rewritten)` | `9ddc38942bcb3acd` |
| `textures/blocks/embers/alchemy_pedestal.png` | `textures/blocks/alchemy_pedestal.png` | `45cbf0cb77707cb4` |
| `models/block/embers/alchemy_pedestal.json` | `models/block/alchemy_pedestal_base.json (texture names rewritten)` | `8ae1c47ac4b3c071` |
| `textures/blocks/embers/crystal_center_top.png` | `textures/blocks/crystal_center_top.png` | `933bdbc1f29fcb61` |
| `models/block/embers/crystal_cell.json` | `models/block/crystal_base.json (texture names rewritten)` | `a60b7bf0427d4fc4` |
| `models/block/embers/ember_injector.json` | `models/block/crystal_grower.json (texture names rewritten)` | `fc8a5192ff99a7dd` |
| `textures/blocks/embers/combustor.png` | `textures/blocks/combustor.png` | `8de909cddf3659ba` |
| `models/block/embers/combustion_chamber.json` | `models/block/combustor.json (texture names rewritten)` | `479ad73098515d15` |
| `textures/blocks/embers/plug.png` | `textures/blocks/plug.png` | `23b9b9578badc450` |
| `textures/blocks/embers/plug_base.png` | `textures/blocks/plug_base.png` | `a9b4d0973642bb64` |
| `models/block/embers/catalytic_plug.json` | `models/block/catalytic_plug_base.json (texture names rewritten)` | `a84d36372c7428b6` |
| `textures/blocks/embers/field_chart_center_base.png` | `textures/blocks/field_chart_center_base.png` | `7d53c5bb1acc94e7` |
| `textures/blocks/embers/field_chart_edge_side.png` | `textures/blocks/field_chart_edge_side.png` | `418f576221b9f606` |
| `models/block/embers/astral_forge.json` | `models/block/field_chart_center.json (texture names rewritten)` | `6964100fca50df8b` |
| `textures/blocks/embers/field_chart_edge_base.png` | `textures/blocks/field_chart_edge_base.png` | `f67c243e3c40655a` |
| `models/block/embers/astral_edge_straight.json` | `models/block/field_chart_edge.json (texture names rewritten)` | `5cb7f14684707ed0` |
| `textures/blocks/embers/field_chart_corner_side.png` | `textures/blocks/field_chart_corner_side.png` | `035e5489acd12a71` |
| `textures/blocks/embers/field_chart_corner_base.png` | `textures/blocks/field_chart_corner_base.png` | `be95d5e6d05bb613` |
| `models/block/embers/astral_edge_corner.json` | `models/block/field_chart_corner.json (texture names rewritten)` | `84d7394b8048a355` |
| `textures/blocks/embers/table_parts.png` | `textures/blocks/table_parts.png` | `35bb2fb2b9b0186d` |
| `textures/blocks/embers/table_top.png` | `textures/blocks/table_top.png` | `6f09c9c5f9d17f53` |
| `models/block/embers/celestial_socketing_altar.json` | `models/block/knowledge_table.json (texture names rewritten)` | `7c51981a20e92b6f` |
| `textures/blocks/embers/steam_engine_copper.png` | `textures/blocks/steam_engine_copper.png` | `40863e8c5b9e53b7` |
| `textures/blocks/embers/steam_engine_iron.png` | `textures/blocks/steam_engine_iron.png` | `8fd4e66e80751e08` |
| `models/block/embers/ember_turbine.json` | `models/block/steam_engine.json (texture names rewritten)` | `51de6009c08bc831` |
| `textures/blocks/embers/dawnstone_plate.png` | `textures/blocks/dawnstone_plate.png` | `66f0a9971bb23636` |
| `models/block/embers/turbine_edge_straight.json` | `models/block/advanced_edge.json (texture names rewritten)` | `a23f7a069339949f` |
| `models/block/embers/turbine_edge_corner.json` | `models/block/advanced_corner.json (texture names rewritten)` | `25033b49a1b9e2b7` |
| `textures/blocks/embers/archaic_geysir.png` | `textures/blocks/archaic_geysir.png` | `6b1080e3c8e94d35` |
| `models/block/embers/archaic_geyser.json` | `models/block/archaic_geysir.json (texture names rewritten)` | `27882b917e95c373` |
| `textures/blocks/embers/ember_funnel_side.png` | `textures/blocks/ember_funnel_side.png` | `aa6d3cb55ff293be` |
| `textures/blocks/embers/ember_funnel_top.png` | `textures/blocks/ember_funnel_top.png` | `74efbd741a346494` |
| `textures/blocks/embers/ember_funnel_bottom.png` | `textures/blocks/ember_funnel_bottom.png` | `370bd3a085f0b6c9` |
| `models/block/embers/geyser_tap.json` | `models/block/ember_funnel.json (texture names rewritten)` | `b3265d516fd39bf7` |
| `textures/blocks/embers/beam_cannon.png` | `textures/blocks/beam_cannon.png` | `94bcb8721c556a1b` |
| `models/block/embers/beam_cannon.json` | `models/block/beam_cannon_base.json + models/block/beam_cannon_gun.json (merged, texture names rewritten)` | `672b5dbd72076dfd` |
| `textures/blocks/embers/cinder_plinth.png` | `textures/blocks/cinder_plinth.png` | `472b3dd229ecb935` |
| `models/block/embers/ember_infusion_matrix.json` | `models/block/cinder_plinth.json (texture names rewritten)` | `7fb5dac3110e3076` |
| `models/block/embers/matrix_edge_straight.json` | `models/block/advanced_edge.json (texture names rewritten)` | `a23f7a069339949f` |
| `models/block/embers/matrix_edge_corner.json` | `models/block/advanced_corner.json (texture names rewritten)` | `25033b49a1b9e2b7` |
| `textures/blocks/embers/catalyzer.png` | `textures/blocks/catalyzer.png` | `4ec9f4141f2d9092` |
| `models/block/embers/starfire_reactor.json` | `models/block/refinery_combiner.json (texture names rewritten)` | `128b9a9340bd8bc3` |
| `models/block/embers/starfire_edge_straight.json` | `models/block/advanced_edge.json (texture names rewritten)` | `650b90cf8f1d9a52` |
| `models/block/embers/starfire_edge_corner.json` | `models/block/advanced_corner.json (texture names rewritten)` | `360613ceb432d16f` |
| `textures/blocks/embers/dawnstone_bars.png` | `textures/blocks/dawnstone_bars.png` | `3e9e3c56f41a6efe` |
| `models/block/embers/ember_charger_mk2.json` | `models/block/charger.json (texture names rewritten)` | `ef7961b5776a6b41` |
| `models/block/embers/ember_singularity.json` | `models/block/mech_core.json (texture names rewritten)` | `049adbc30a0ed2b3` |
| `textures/blocks/embers/archaic_bricks.png` | `textures/blocks/archaic_bricks.png` | `0c6604caa54d73d7` |
| `models/block/embers/singularity_edge_straight.json` | `models/block/advanced_edge.json (texture names rewritten)` | `2d5cdfb8636c73f5` |
| `models/block/embers/singularity_edge_corner.json` | `models/block/advanced_corner.json (texture names rewritten)` | `381848fc5e2e54d9` |
| `models/block/embers/dawn_reactor_mk2.json` | `models/block/boiler_base.json (texture names rewritten)` | `ac63659f3ca8750b` |
| `models/block/embers/dawn_reactor_edge_straight.json` | `models/block/inferno_forge_edge.json (texture names rewritten)` | `07cc988b7ccc0147` |
| `models/block/embers/dawn_reactor_edge_corner.json` | `models/block/inferno_forge_corner_top.json (texture names rewritten)` | `09b788ad4c9fde8b` |
| `models/block/embers/dawn_reactor.json` | `models/block/cinder_plinth.json (texture names rewritten)` | `7fb5dac3110e3076` |
| `models/block/embers/dawn_edge_straight.json` | `models/block/advanced_edge.json (texture names rewritten)` | `a23f7a069339949f` |
| `models/block/embers/dawn_edge_corner.json` | `models/block/advanced_corner.json (texture names rewritten)` | `25033b49a1b9e2b7` |
| `models/block/embers/ember_charger.json` | `models/block/charger.json (texture names rewritten)` | `0bc7984b10eb2cc6` |
| `textures/blocks/embers/boiler_connector.png` | `textures/blocks/boiler_connector.png` | `339357c2abd5374b` |
| `textures/blocks/embers/big_boiler.png` | `textures/blocks/big_boiler.png` | `b9e907f13bb4405c` |
| `models/block/embers/heart_of_the_forge.json` | `models/block/big_boiler_bottom.json (texture names rewritten)` | `c61a7e5f8a264778` |
| `models/block/embers/heart_edge_straight.json` | `models/block/advanced_edge.json (texture names rewritten)` | `66c663ec1ec8d105` |
| `models/block/embers/heart_edge_corner.json` | `models/block/advanced_corner.json (texture names rewritten)` | `583746db449da709` |
| `models/block/embers/lattice_node.json` | `models/block/catalyzer.json (texture names rewritten)` | `ffde2c7b22dfea56` |
| `models/block/embers/chrono_forge.json` | `models/block/inferno_forge.json (texture names rewritten)` | `af9b4225b0707b19` |
| `models/block/embers/chrono_edge_straight.json` | `models/block/inferno_forge_edge.json (texture names rewritten)` | `8f2908da020b7176` |
| `models/block/embers/chrono_edge_corner.json` | `models/block/inferno_forge_corner_top.json (texture names rewritten)` | `5cfe861d30ab3ff1` |
| `models/block/embers/rift_bore.json` | `models/block/ember_bore_center.json (texture names rewritten)` | `30b581315a4732f0` |
| `models/block/embers/rift_edge_straight.json` | `models/block/mech_edge_straight.json (texture names rewritten)` | `9c009bc4a91240a5` |
| `models/block/embers/rift_edge_corner.json` | `models/block/mech_edge_corner.json (texture names rewritten)` | `2bb92b06a35a8311` |
| `models/block/embers/eternal_forge.json` | `models/block/big_boiler_bottom.json (texture names rewritten)` | `1a32b9a101380f66` |
| `models/block/embers/eternal_edge_straight.json` | `models/block/inferno_forge_edge.json (texture names rewritten)` | `f1e7c1a0ad71fad9` |
| `models/block/embers/eternal_edge_corner.json` | `models/block/inferno_forge_corner_bottom.json (texture names rewritten)` | `6fe02f136fcde9ed` |
| `models/block/embers/stellar_hearth.json` | `models/block/catalyzer.json (texture names rewritten)` | `a3b65ceb537960c3` |
| `textures/blocks/embers/crystal_material.png` | `textures/blocks/crystal_material.png` | `037a7dd8cc827ffc` |
| `textures/blocks/embers/ashen_tile.png` | `textures/blocks/ashen_tile.png` | `45ced5825b646d3f` |
| `models/block/embers/hearth_edge_straight.json` | `models/block/advanced_edge.json (texture names rewritten)` | `39678d9fb9e4a60d` |
| `models/block/embers/hearth_edge_corner.json` | `models/block/advanced_corner.json (texture names rewritten)` | `a82b576d88d72622` |
| `textures/blocks/embers/archaic_light_side.png` | `textures/blocks/archaic_light_side.png` | `e668b148a21aa79c` |
| `textures/blocks/embers/archaic_light_top.png` | `textures/blocks/archaic_light_top.png` | `ad86ba32d87620a3` |
| `textures/blocks/embers/ashen_stone.png` | `textures/blocks/ashen_stone.png` | `aeee3f384404d697` |
| `textures/blocks/embers/block_caminite_large_brick.png` | `textures/blocks/block_caminite_large_brick.png` | `eb8d7ac3e71083e4` |
| `textures/blocks/embers/bore_blade.png` | `textures/blocks/bore_blade.png` | `a187d4bcd89c2006` |
| `textures/blocks/embers/stamp_top.png` | `textures/blocks/stamp_top.png` | `e830d9164c7a5ee9` |
| `textures/blocks/embers/mnemonic_on.png` | `textures/blocks/mnemonic_on.png` | `f0fa82a333ec2300` |
| `textures/blocks/embers/mnemonic_on.png.mcmeta` | `textures/blocks/mnemonic_on.png.mcmeta` | `6a19bef21d66aac8` |
| `textures/items/embers/dust_ember.png` | `textures/items/dust_ember.png` | `57938f97e6510bca` |
| `textures/items/embers/shard_ember.png` | `textures/items/shard_ember.png` | `927add205870d2dd` |
| `textures/items/embers/crystal_ember.png` | `textures/items/crystal_ember.png` | `3ac3cc005636a141` |
| `textures/items/embers/blend_caminite.png` | `textures/items/blend_caminite.png` | `4be694834996cea5` |
| `textures/items/embers/brick_caminite.png` | `textures/items/brick_caminite.png` | `f8296627b6c8ca11` |
| `textures/items/embers/plate_caminite.png` | `textures/items/plate_caminite.png` | `e62501e4508756c8` |
| `textures/items/embers/plate_caminite_raw.png` | `textures/items/plate_caminite_raw.png` | `9fa15452d6146e5d` |
| `textures/items/embers/brick_archaic.png` | `textures/items/brick_archaic.png` | `e8593d037f875876` |
| `textures/items/embers/ancient_motive_core.png` | `textures/items/ancient_motive_core.png` | `2ef4bdbd0b3def29` |
| `textures/items/embers/tinker_hammer.png` | `textures/items/tinker_hammer.png` | `87af34d670ab7116` |
| `textures/items/embers/codex.png` | `textures/items/codex.png` | `85aebeec95349b4c` |
| `textures/items/embers/ember_meter.png` | `textures/items/ember_meter.png` | `77098cc62d120697` |
| `textures/items/embers/stamp_bar.png` | `textures/items/stamp_bar.png` | `d58dd67c449dae4d` |
| `textures/items/embers/stamp_plate.png` | `textures/items/stamp_plate.png` | `37a728043f4e1d9e` |
| `textures/items/embers/stamp_flat.png` | `textures/items/stamp_flat.png` | `8f0270a92fb4f5a7` |
| `textures/items/embers/bar_stamp_raw.png` | `textures/items/bar_stamp_raw.png` | `71f712c7fda16480` |
| `textures/items/embers/plate_stamp_raw.png` | `textures/items/plate_stamp_raw.png` | `87915e211d72a626` |
| `textures/items/embers/flat_stamp_raw.png` | `textures/items/flat_stamp_raw.png` | `c152fbe0d934068d` |
| `textures/items/embers/golems_eye.png` | `textures/items/golems_eye.png` | `0c486df6fdd26a97` |
| `textures/items/embers/superheater.png` | `textures/items/superheater.png` | `cbe9c78f4773a3e5` |
| `textures/items/embers/blasting_core.png` | `textures/items/blasting_core.png` | `c6cdaf428fc5e7aa` |
| `textures/items/embers/aspectus_dawnstone.png` | `textures/items/aspectus_dawnstone.png` | `10729695fa347b80` |
| `textures/items/embers/archaic_circuit.png` | `textures/items/archaic_circuit.png` | `005aa5637ef83ced` |
| `textures/items/embers/ember_jar.png` | `textures/items/ember_jar.png` | `c9b5ffbe23e49a8d` |
| `textures/items/embers/caster_orb.png` | `textures/items/caster_orb.png` | `162a053b493a1452` |
| `textures/items/embers/resonating_bell.png` | `textures/items/resonating_bell.png` | `82138e56bd5fc866` |
| `textures/items/embers/winding_gears.png` | `textures/items/winding_gears.png` | `1d4c4e7d9ea40598` |
| `textures/items/embers/winding_gears.png.mcmeta` | `textures/items/winding_gears.png.mcmeta` | `f3ef12476718e3e3` |
| `textures/items/embers/rocket_booster.png` | `textures/items/rocket_booster.png` | `e59b484f1a57ce86` |
| `textures/items/embers/aspectus_iron.png` | `textures/items/aspectus_iron.png` | `539b26f9372325ad` |
| `textures/items/embers/aspectus_copper.png` | `textures/items/aspectus_copper.png` | `0fd8e3735efe8b81` |
| `textures/items/embers/aspectus_lead.png` | `textures/items/aspectus_lead.png` | `a086148d7b64239d` |
| `textures/items/embers/aspectus_silver.png` | `textures/items/aspectus_silver.png` | `67733bfec1468772` |
| `textures/items/embers/eldritch_insignia.png` | `textures/items/eldritch_insignia.png` | `09a0556cc26a4a00` |
| `textures/items/embers/intelligent_apparatus.png` | `textures/items/intelligent_apparatus.png` | `1c0b234c2e88884c` |
| `textures/items/embers/focal_lens.png` | `textures/items/focal_lens.png` | `6823b9fe6b9bc0ee` |
| `textures/items/embers/shifting_scales.png` | `textures/items/shifting_scales.png` | `eccde486064e6981` |
| `textures/items/embers/shifting_scales.png.mcmeta` | `textures/items/shifting_scales.png.mcmeta` | `ecf791f736461241` |
| `textures/items/embers/wildfire_core.png` | `textures/items/wildfire_core.png` | `44414f5663061e67` |
| `textures/items/embers/ashen_cloak_chest.png` | `textures/items/ashen_cloak_chest.png` | `ee949037a17dbe7b` |
| `textures/items/embers/ashen_cloak_legs.png` | `textures/items/ashen_cloak_legs.png` | `9c39b794ee2f5c66` |
| `textures/items/embers/ashen_cloak_boots.png` | `textures/items/ashen_cloak_boots.png` | `cbd6eb87af7b8158` |
| `textures/items/embers/ember_crystal_cluster.png` | `textures/items/ember_crystal_cluster.png` | `452cf1056d4354a4` |
| `textures/items/embers/ashen_cloth.png` | `textures/items/ashen_cloth.png` | `343834995e308bd3` |
| `textures/items/embers/tyrfing.png` | `textures/items/tyrfing.png` | `2f79549157188552` |
| `textures/items/embers/core_stone.png` | `textures/items/core_stone.png` | `c1f9ce1188d91207` |
| `textures/items/embers/spark_plug.png` | `textures/items/spark_plug.png` | `aa4ba83049a77c67` |
| `textures/items/embers/crystal_lenses.png` | `textures/items/crystal_lenses.png` | `06a29048231e4326` |
| `textures/items/embers/glimmer_shard.png` | `textures/items/glimmer_shard.png` | `7983bdf2ca51c219` |
| `textures/items/embers/ember_cartridge.png` | `textures/items/ember_cartridge.png` | `572ebdec09f17750` |
| `textures/items/embers/glimmer_shard.png` | `textures/items/glimmer_shard.png` | `7983bdf2ca51c219` |
| `textures/items/embers/ember_cartridge.png` | `textures/items/ember_cartridge.png` | `572ebdec09f17750` |
| `textures/items/embers/jet_augment.png` | `textures/items/jet_augment.png` | `96eb0ed6c787bf43` |
| `textures/items/embers/inflictor_gem.png` | `textures/items/inflictor_gem.png` | `ef8b74c0fbbe4bc7` |
| `textures/items/embers/radiant_crown.png` | `textures/items/radiant_crown.png` | `efa36c3641ef8ca3` |
| `textures/items/embers/flame_shield.png` | `textures/items/flame_shield.png` | `7e823f01de11ff97` |
| `textures/items/embers/explosion_charm.png` | `textures/items/explosion_charm.png` | `eca9bfd0e966376b` |
| `textures/items/embers/alchemic_seed.png` | `textures/items/alchemic_seed.png` | `174705f38765a8c0` |
| `textures/items/embers/sigil_sun.png` | `textures/items/sigil_sun.png` | `ddb52a703e000127` |
| `textures/items/embers/fulgurite.png` | `textures/items/fulgurite.png` | `57a30a7a2ef99f83` |
| `textures/items/embers/eyepiece.png` | `textures/items/eyepiece.png` | `2b6cb2720f2bdb7f` |
| `textures/items/embers/mantle_bulb.png` | `textures/items/mantle_bulb.png` | `af06f2da1188e364` |
| `textures/items/embers/ember_ring.png` | `textures/items/ember_ring.png` | `bf7217ce6b141d8c` |
| `textures/items/embers/glimmer_charm.png` | `textures/items/glimmer_charm.png` | `e60c422484a2e86a` |
| `textures/items/embers/alchemic_shard.png` | `textures/items/alchemic_shard.png` | `3303e92634386cc3` |
| `textures/entity/embers/golem.png` | `textures/entity/golem.png` | `af4c43fb097fb2e4` |
| `textures/entity/embers/golem_eye.png` | `textures/entity/golem_eye.png` | `57a8044eebd29a15` |
| `textures/entity/embers/particle_glow.png` | `textures/entity/particle_glow.png` | `b2047c09bbdff150` |
| `textures/entity/embers/particle_mote.png` | `textures/entity/particle_mote.png` | `679eb5daaec00b99` |
| `textures/entity/embers/particle_smoke.png` | `textures/entity/particle_smoke.png` | `19a79eaae2293a21` |
| `textures/entity/embers/particle_star.png` | `textures/entity/particle_star.png` | `1ea9783425353b98` |
| `textures/gui/embers/codex_category.png` | `textures/gui/codex_category.png` | `62fc7c92acd8e0c7` |
| `textures/gui/embers/codex_index.png` | `textures/gui/codex_index.png` | `538113c85077efe3` |
| `textures/gui/embers/codex_normal.png` | `textures/gui/codex_normal.png` | `2c62bb3b3ac4a4fa` |
| `textures/gui/embers/codex_pageicons.png` | `textures/gui/codex_pageicons.png` | `a98935bb62917c9b` |
| `textures/gui/embers/codex_parts.png` | `textures/gui/codex_parts.png` | `023877622cced79c` |
| `textures/gui/embers/ember_meter_overlay.png` | `textures/gui/ember_meter_overlay.png` | `2e213c3a0d552130` |
| `textures/gui/embers/ember_meter_pointer.png` | `textures/gui/ember_meter_pointer.png` | `e4698c1731b03b23` |
| `sounds/embers/generator_hold_embers.ogg` | `sounds/generator_hold_embers.ogg` | `7b940c8248c47c7d` |
| `sounds/embers/activator/plume1.ogg` | `sounds/activator/plume1.ogg` | `0b09732b7d1d6e75` |
| `sounds/embers/activator/plume2.ogg` | `sounds/activator/plume2.ogg` | `c3c577bc23426ccd` |
| `sounds/embers/stamper/down1.ogg` | `sounds/stamper/down1.ogg` | `805587c1085d0518` |
| `sounds/embers/stamper/down2.ogg` | `sounds/stamper/down2.ogg` | `3c23758823bfe995` |
| `sounds/embers/stamper/down3.ogg` | `sounds/stamper/down3.ogg` | `3d869da88a5a72c6` |
| `sounds/embers/stamper/up1.ogg` | `sounds/stamper/up1.ogg` | `1f9a320d6b6c432e` |
| `sounds/embers/stamper/up2.ogg` | `sounds/stamper/up2.ogg` | `cde60571d2b3c5bd` |
| `sounds/embers/stamper/up3.ogg` | `sounds/stamper/up3.ogg` | `364e5bfc0dc387d4` |
| `sounds/embers/ember_bore/start.ogg` | `sounds/ember_bore/start.ogg` | `33f625dab9a25a0f` |
| `sounds/embers/ember_bore/stop.ogg` | `sounds/ember_bore/stop.ogg` | `138ec4b90fbb5221` |
| `sounds/embers/ember_bore/run_loop.ogg` | `sounds/ember_bore/run_loop.ogg` | `3e46036ac25e4b41` |
| `sounds/embers/ember_bore/mine_loop.ogg` | `sounds/ember_bore/mine_loop.ogg` | `eccd5e1c832bf43c` |
| `sounds/embers/melter_loop.ogg` | `sounds/melter_loop.ogg` | `72bf11886b0f168f` |
| `sounds/embers/mixer_loop.ogg` | `sounds/mixer_loop.ogg` | `0b574f6a0e251554` |
| `sounds/embers/ember_transmission/emit1.ogg` | `sounds/ember_transmission/emit1.ogg` | `d77904ba96391d97` |
| `sounds/embers/ember_transmission/emit2.ogg` | `sounds/ember_transmission/emit2.ogg` | `c35e15cc4ca7a9e7` |
| `sounds/embers/ember_transmission/emit3.ogg` | `sounds/ember_transmission/emit3.ogg` | `44d16b16ede800a6` |
| `sounds/embers/ember_transmission/emit4.ogg` | `sounds/ember_transmission/emit4.ogg` | `e5b7ddd0021af83e` |
| `sounds/embers/ember_transmission/emit_big1.ogg` | `sounds/ember_transmission/emit_big1.ogg` | `74590a6e53620435` |
| `sounds/embers/ember_transmission/emit_big2.ogg` | `sounds/ember_transmission/emit_big2.ogg` | `01a1daa2f746c778` |
| `sounds/embers/ember_transmission/emit_big3.ogg` | `sounds/ember_transmission/emit_big3.ogg` | `290f9b86e4347d29` |
| `sounds/embers/ember_transmission/emit_big4.ogg` | `sounds/ember_transmission/emit_big4.ogg` | `9e844d17bd4399c7` |
| `sounds/embers/ember_transmission/recep1.ogg` | `sounds/ember_transmission/recep1.ogg` | `a539843b24f74a97` |
| `sounds/embers/ember_transmission/recep2.ogg` | `sounds/ember_transmission/recep2.ogg` | `e177e25fb43940a6` |
| `sounds/embers/ember_transmission/recep3.ogg` | `sounds/ember_transmission/recep3.ogg` | `1f3a6c1b10abe399` |
| `sounds/embers/ember_transmission/recep4.ogg` | `sounds/ember_transmission/recep4.ogg` | `48d2e73fb6c3a7c8` |
| `sounds/embers/ember_transmission/recep_big1.ogg` | `sounds/ember_transmission/recep_big1.ogg` | `fbd771cc3d036e0f` |
| `sounds/embers/ember_transmission/recep_big2.ogg` | `sounds/ember_transmission/recep_big2.ogg` | `cac9bf36e50cfcea` |
| `sounds/embers/ember_transmission/recep_big3.ogg` | `sounds/ember_transmission/recep_big3.ogg` | `ce752edd0ec5d49a` |
| `sounds/embers/ember_transmission/recep_big4.ogg` | `sounds/ember_transmission/recep_big4.ogg` | `75aee9317f92af3a` |
| `sounds/embers/ancient_codex/open.ogg` | `sounds/ancient_codex/open.ogg` | `045723719a65feab` |
| `sounds/embers/ancient_codex/close.ogg` | `sounds/ancient_codex/close.ogg` | `cd4199a83ff12e36` |
| `sounds/embers/ancient_codex/flip1.ogg` | `sounds/ancient_codex/flip1.ogg` | `970f8b4236ff7042` |
| `sounds/embers/ancient_codex/flip2.ogg` | `sounds/ancient_codex/flip2.ogg` | `9db771e2211a4fe8` |
| `sounds/embers/ancient_codex/category_open.ogg` | `sounds/ancient_codex/category_open.ogg` | `d952e503c0d3c1c1` |
| `sounds/embers/ancient_codex/category_close.ogg` | `sounds/ancient_codex/category_close.ogg` | `609c157f4d6641e5` |
| `sounds/embers/agolem/die.ogg` | `sounds/agolem/die.ogg` | `e8767f16a0b997d4` |
| `sounds/embers/agolem/hit1.ogg` | `sounds/agolem/hit1.ogg` | `a20b20c1fb62bd8e` |
| `sounds/embers/agolem/hit2.ogg` | `sounds/agolem/hit2.ogg` | `4767d59246abb287` |
| `sounds/embers/agolem/hit3.ogg` | `sounds/agolem/hit3.ogg` | `fe0b6a6334855443` |
| `sounds/embers/agolem/hit4.ogg` | `sounds/agolem/hit4.ogg` | `fc7b3d5dce4d0ac2` |
| `sounds/embers/agolem/punch1.ogg` | `sounds/agolem/punch1.ogg` | `dbb942bf96163894` |
| `sounds/embers/agolem/punch2.ogg` | `sounds/agolem/punch2.ogg` | `8286ca9a99db7254` |
| `sounds/embers/agolem/punch3.ogg` | `sounds/agolem/punch3.ogg` | `ae0183e028c68096` |
| `sounds/embers/agolem/punch4.ogg` | `sounds/agolem/punch4.ogg` | `3c47b785a9b039fd` |
| `sounds/embers/agolem/step1.ogg` | `sounds/agolem/step1.ogg` | `2c610a4042422423` |
| `sounds/embers/agolem/step2.ogg` | `sounds/agolem/step2.ogg` | `585a927f8f8c29f8` |
| `sounds/embers/agolem/step3.ogg` | `sounds/agolem/step3.ogg` | `aed7c981f7824b89` |
| `sounds/embers/agolem/step4.ogg` | `sounds/agolem/step4.ogg` | `28edc81bff4ce6dd` |
| `(src/main/sounds/embers.json)` | `sounds.json (converted to the 1.7.10 format, selected events)` | `7ea81cc3a6fd2007` |
| `(src/main/lang/embers.lang)` | `lang/en_US.lang` (selected names and Codex pages, keys renamed) plus `tools/lang_embers_valier.lang` | |
