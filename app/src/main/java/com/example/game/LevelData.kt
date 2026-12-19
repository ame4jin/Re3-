package com.example.game

enum class BlockMaterial {
    STONE_WALL,
    CLIMB_STONE,
    WOOD_CRATE,
    WOOD_BRIDGE,
    LOW_COVER,
    DARK_STONE,
    PILLAR,
    ROOF_CAP
}

enum class ClimbFace {
    NORTH, // -Z normal (player stands on Z < minZ facing +Z)
    SOUTH, // +Z normal (player stands on Z > maxZ facing -Z)
    WEST,  // -X normal (player stands on X < minX facing +X)
    EAST   // +X normal (player stands on X > maxX facing -X)
}

data class WorldBlock(
    val id: String,
    val bounds: Aabb,
    val material: BlockMaterial,
    val climbFaces: Set<ClimbFace> = emptySet(),
    val autoMantle: Boolean = true,
    val hasLadder: Boolean = false,
    val allowWallCover: Boolean = true
)

data class GrassPatch(
    val cx: Float,
    val cz: Float,
    val radius: Float,
    val y: Float = 0f
)

data class BrazierLight(
    val x: Float,
    val y: Float,
    val z: Float,
    val phaseOffset: Float
)

data class PatrolGuardDef(
    val id: Int,
    val waypoints: List<Vec3>,
    val speed: Float = 1.45f,
    val viewDistance: Float = 7.4f,
    val viewHalfAngleDeg: Float = 36f
)

/**
 * Compact 18m x 18m stealth training courtyard crafted for fast testing of:
 *  - Running & sprinting around the central lanes
 *  - Standing & crouching wall-lean cover & corner peeking
 *  - Crouch-only crawl archway
 *  - Climbing crates, chalk-marked ledges, and wooden ladder watch platform
 *  - Sneaking past 1 Practice Sentinel Dummy with full enemy AI vision & hearing
 */
object LevelData {
    const val ARENA_HALF_SIZE = 9.2f
    val PLAYER_SPAWN = Vec3(-1.8f, 0f, 5.2f)
    const val PLAYER_SPAWN_YAW = 180f // Facing -Z into the compact training yard

    private fun box(
        id: String,
        cx: Float,
        minY: Float,
        cz: Float,
        w: Float,
        h: Float,
        d: Float,
        material: BlockMaterial,
        climbFaces: Set<ClimbFace> = emptySet(),
        autoMantle: Boolean = true,
        hasLadder: Boolean = false,
        allowWallCover: Boolean = true
    ): WorldBlock = WorldBlock(
        id = id,
        bounds = Aabb(
            cx - w * 0.5f, minY, cz - d * 0.5f,
            cx + w * 0.5f, minY + h, cz + d * 0.5f
        ),
        material = material,
        climbFaces = climbFaces,
        autoMantle = autoMantle,
        hasLadder = hasLadder,
        allowWallCover = allowWallCover
    )

    val allFaces = setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)

    val blocks: List<WorldBlock> = listOf(
        // === Compact Perimeter Courtyard Walls ===
        box("wall_north", 0f, 0f, -ARENA_HALF_SIZE, ARENA_HALF_SIZE * 2f + 1.0f, 3.6f, 1.0f, BlockMaterial.STONE_WALL),
        box("wall_south", 0f, 0f, ARENA_HALF_SIZE, ARENA_HALF_SIZE * 2f + 1.0f, 3.2f, 1.0f, BlockMaterial.STONE_WALL),
        box("wall_west", -ARENA_HALF_SIZE, 0f, 0f, 1.0f, 3.4f, ARENA_HALF_SIZE * 2f - 1.02f, BlockMaterial.STONE_WALL),
        box("wall_east", ARENA_HALF_SIZE, 0f, 0f, 1.0f, 3.4f, ARENA_HALF_SIZE * 2f - 1.02f, BlockMaterial.STONE_WALL),

        // Corner bastions (stepped cleanly proud of perimeter walls to prevent coplanar Z-fighting)
        box("corner_nw", -8.66f, 0f, -8.66f, 2.18f, 4.4f, 2.18f, BlockMaterial.DARK_STONE),
        box("corner_ne", 8.66f, 0f, -8.66f, 2.18f, 4.4f, 2.18f, BlockMaterial.DARK_STONE),
        box("corner_sw", -8.66f, 0f, 8.66f, 2.18f, 3.8f, 2.18f, BlockMaterial.DARK_STONE),
        box("corner_se", 8.66f, 0f, 8.66f, 2.18f, 3.8f, 2.18f, BlockMaterial.DARK_STONE),

        // === CENTRAL WALL-LEAN & CORNER-PEEK COVER WALL ===
        // Ideal tall stone pillar wall directly ahead of spawn for testing standing lean + corner peek!
        box("cover_tall_center", -1.6f, 0f, 1.5f, 3.0f, 2.5f, 0.85f, BlockMaterial.STONE_WALL, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        box("cover_tall_cap", -1.6f, 2.42f, 1.5f, 3.2f, 0.16f, 1.0f, BlockMaterial.ROOF_CAP, allowWallCover = false),

        // Low waist-high cover wall for crouched wall-lean hiding!
        box("cover_low_right", 2.4f, 0f, 2.6f, 2.8f, 1.10f, 0.65f, BlockMaterial.LOW_COVER, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),

        // === NORTH CLIMBABLE PLATFORM & WATCHTOWER ===
        box(
            "tower_base", 0.5f, 0f, -5.2f, 4.8f, 2.25f, 3.4f,
            BlockMaterial.CLIMB_STONE,
            climbFaces = setOf(ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST),
            hasLadder = true
        ),
        box("tower_trim", 0.5f, 2.15f, -5.2f, 5.05f, 0.18f, 3.65f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        box("tower_merlon_l", -1.6f, 2.31f, -6.55f, 0.7f, 0.72f, 0.5f, BlockMaterial.DARK_STONE),
        box("tower_merlon_r", 2.6f, 2.31f, -6.55f, 0.7f, 0.72f, 0.5f, BlockMaterial.DARK_STONE),

        // === STAIR-STEPPED WOODEN CRATES (Jump / Vault / Quick Climb) ===
        box("crate_step_1", -3.0f, 0f, -3.5f, 1.25f, 1.08f, 1.25f, BlockMaterial.WOOD_CRATE, allFaces),
        box("crate_step_2", -3.0f, 0f, -5.0f, 1.4f, 1.85f, 1.4f, BlockMaterial.WOOD_CRATE, allFaces),
        box("crate_east", 5.2f, 0f, -2.0f, 1.3f, 1.15f, 1.3f, BlockMaterial.WOOD_CRATE, allFaces),

        // === COMPACT CROUCH-ONLY CRAWL ARCHWAY (West Wall) ===
        box("tunnel_pillar_w", -7.2f, 0f, 1.6f, 0.9f, 2.54f, 3.58f, BlockMaterial.STONE_WALL),
        box("tunnel_pillar_e", -4.4f, 0f, 1.6f, 0.75f, 2.54f, 3.58f, BlockMaterial.STONE_WALL),
        // Lintel beam starting at Y = 1.34m (only crouchable!) stepped clear of pillar faces
        box("tunnel_roof", -5.84f, 1.34f, 1.6f, 3.74f, 1.24f, 3.68f, BlockMaterial.DARK_STONE, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        box("tunnel_roof_cap", -5.84f, 2.52f, 1.6f, 3.96f, 0.16f, 3.88f, BlockMaterial.ROOF_CAP, allowWallCover = false),

        // === CORNER PEEK PILLAR (East Courtyard) ===
        box("peek_pillar_e", 5.0f, 0f, 1.8f, 1.1f, 3.0f, 1.1f, BlockMaterial.PILLAR, allFaces)
    )

    val grassPatches: List<GrassPatch> = emptyList()

    val braziers: List<BrazierLight> = listOf(
        BrazierLight(x = -6.8f, y = 1.05f, z = 6.2f, phaseOffset = 0.0f),
        BrazierLight(x = 6.8f, y = 1.05f, z = 6.2f, phaseOffset = 1.9f),
        BrazierLight(x = -1.7f, y = 2.40f, z = -3.7f, phaseOffset = 3.2f),
        BrazierLight(x = 2.6f, y = 2.40f, z = -3.7f, phaseOffset = 4.6f)
    )

    // Solid colliders matching the rendered brazier stone pedestals & iron bowls (0.54m x 0.54m)
    val brazierColliders: List<Aabb> = braziers.map { br ->
        Aabb(
            minX = br.x - 0.28f,
            minY = br.y - 1.05f,
            minZ = br.z - 0.28f,
            maxX = br.x + 0.28f,
            maxY = br.y + 0.14f,
            maxZ = br.z + 0.28f
        )
    }

    // ONLY 1 Practice Sentinel Dummy with full enemy vision cone, LOS blocking, hearing & alert AI.
    // Waypoints form an unobstructed loop staying well clear of cover walls, crates, and pillars.
    val patrolGuards: List<PatrolGuardDef> = listOf(
        PatrolGuardDef(
            id = 0,
            waypoints = listOf(
                Vec3(0.55f, 0f, -1.6f),
                Vec3(3.6f, 0f, -1.6f),
                Vec3(3.75f, 0f, 0.55f),
                Vec3(0.55f, 0f, 0.45f)
            ),
            speed = 1.35f,
            viewDistance = 7.4f,
            viewHalfAngleDeg = 38f
        )
    )
}
