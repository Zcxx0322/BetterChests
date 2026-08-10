#!/bin/bash
# Generate blockstate, model, and loot table JSON files for all chest tiers.
# Run from the project root directory.

MOD_ID="morechest"
ASSETS="src/main/resources/assets/${MOD_ID}"
DATA="src/main/resources/data/${MOD_ID}"

# Tier definitions: name
TIERS=("wood" "copper" "iron" "gold" "diamond" "emerald" "netherite")

for TIER in "${TIERS[@]}"; do
    BLOCK_ID="${TIER}_chest"

    # --- Blockstate JSON ---
    mkdir -p "${ASSETS}/blockstates"
    cat > "${ASSETS}/blockstates/${BLOCK_ID}.json" << EOF
{
    "variants": {
        "facing=east,type=single,waterlogged=false": { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=east,type=single,waterlogged=true":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=east,type=left,waterlogged=false":   { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=east,type=left,waterlogged=true":    { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=east,type=right,waterlogged=false":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=east,type=right,waterlogged=true":   { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=north,type=single,waterlogged=false": { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=north,type=single,waterlogged=true":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=north,type=left,waterlogged=false":   { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=north,type=left,waterlogged=true":    { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=north,type=right,waterlogged=false":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=north,type=right,waterlogged=true":   { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=south,type=single,waterlogged=false": { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=south,type=single,waterlogged=true":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=south,type=left,waterlogged=false":   { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=south,type=left,waterlogged=true":    { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=south,type=right,waterlogged=false":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=south,type=right,waterlogged=true":   { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=west,type=single,waterlogged=false": { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=west,type=single,waterlogged=true":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=west,type=left,waterlogged=false":   { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=west,type=left,waterlogged=true":    { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=west,type=right,waterlogged=false":  { "model": "${MOD_ID}:block/${BLOCK_ID}" },
        "facing=west,type=right,waterlogged=true":   { "model": "${MOD_ID}:block/${BLOCK_ID}" }
    }
}
EOF

    # --- Block Model JSON (particle-only, rendered by ChestRenderer BER) ---
    mkdir -p "${ASSETS}/models/block"
    cat > "${ASSETS}/models/block/${BLOCK_ID}.json" << EOF
{
    "textures": {
        "particle": "${MOD_ID}:block/${BLOCK_ID}"
    }
}
EOF

    # --- Item Model JSON (parent points to block model) ---
    mkdir -p "${ASSETS}/models/item"
    cat > "${ASSETS}/models/item/${BLOCK_ID}.json" << EOF
{
    "parent": "${MOD_ID}:block/${BLOCK_ID}"
}
EOF

    # --- Loot Table (drops self) ---
    mkdir -p "${DATA}/loot_table/blocks"
    cat > "${DATA}/loot_table/blocks/${BLOCK_ID}.json" << EOF
{
    "type": "minecraft:block",
    "pools": [
        {
            "rolls": 1,
            "entries": [
                {
                    "type": "minecraft:item",
                    "name": "${MOD_ID}:${BLOCK_ID}"
                }
            ],
            "conditions": [
                {
                    "condition": "minecraft:survives_explosion"
                }
            ]
        }
    ]
}
EOF

    echo "Generated files for: ${BLOCK_ID}"
done

echo "Done! Generated $((${#TIERS[@]} * 4)) files."
