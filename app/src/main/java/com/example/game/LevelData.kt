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
    const val ARENA_HALF_SIZE = 9.5f
    val PLAYER_SPAWN = Vec3(-5.8f, 0f, 6.2f)
    const val PLAYER_SPAWN_YAW = 210f // Facing northeast toward the courtyard ruins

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
        // === Perimeter Boundary Walls (matching isometric concept art) ===
        box("wall_north", 0f, 0f, -ARENA_HALF_SIZE, ARENA_HALF_SIZE * 2f + 1.0f, 3.8f, 1.0f, BlockMaterial.STONE_WALL),
        box("wall_south", 0f, 0f, ARENA_HALF_SIZE, ARENA_HALF_SIZE * 2f + 1.0f, 3.2f, 1.0f, BlockMaterial.STONE_WALL),
        box("wall_west", -ARENA_HALF_SIZE, 0f, 0f, 1.0f, 3.6f, ARENA_HALF_SIZE * 2f - 1.0f, BlockMaterial.STONE_WALL),
        box("wall_east", ARENA_HALF_SIZE, 0f, 0f, 1.0f, 3.6f, ARENA_HALF_SIZE * 2f - 1.0f, BlockMaterial.STONE_WALL),

        // === Left Ruined Curved Wall & Low Wooden Fence (Concept Art Bottom-Left Entrance) ===
        box("ruin_wall_left", -5.2f, 0f, 3.4f, 4.2f, 2.2f, 0.9f, BlockMaterial.STONE_WALL, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        box("fence_post_1", -6.4f, 0f, 5.8f, 0.4f, 1.1f, 0.4f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_post_2", -4.2f, 0f, 4.6f, 0.4f, 1.1f, 0.4f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),

        // === Central Tall Stone Watchtower with Wooden Scaffolding & Climbable Ledges (Concept Art Center-Left) ===
        box(
            "watch_tower", -2.2f, 0f, -2.8f, 3.6f, 4.2f, 3.6f,
            BlockMaterial.CLIMB_STONE,
            climbFaces = setOf(ClimbFace.SOUTH, ClimbFace.EAST),
            hasLadder = true
        ),
        // Scaffolding wooden platform at top of tower
        box("scaffold_platform", -2.2f, 3.0f, -2.8f, 3.8f, 0.3f, 3.8f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        // Wooden support posts & ramp beams for scaffolding
        box("scaffold_post_1", -0.5f, 0f, -1.2f, 0.35f, 3.0f, 0.35f, BlockMaterial.WOOD_CRATE, allowWallCover = false),
        box("scaffold_post_2", -0.5f, 0f, -4.4f, 0.35f, 3.0f, 0.35f, BlockMaterial.WOOD_CRATE, allowWallCover = false),

        // === Right Ruined Stone Enclosure / Inner Hall with Arched Gateway & Iron Portcullis (Concept Art Right) ===
        box("hall_back_wall", 4.5f, 0f, -5.8f, 6.2f, 3.6f, 1.0f, BlockMaterial.STONE_WALL),
        box("hall_side_north", 7.2f, 0f, -2.2f, 1.0f, 3.6f, 6.2f, BlockMaterial.STONE_WALL),
        box("hall_side_south", 2.2f, 0f, -1.2f, 1.0f, 2.6f, 4.2f, BlockMaterial.STONE_WALL, setOf(ClimbFace.WEST, ClimbFace.EAST)),
        // Front gateway arch wall
        box("gateway_pillar_l", 6.8f, 0f, 1.2f, 1.2f, 3.0f, 1.2f, BlockMaterial.STONE_WALL),
        box("gateway_pillar_r", 3.8f, 0f, 1.2f, 1.2f, 2.2f, 1.2f, BlockMaterial.STONE_WALL, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        box("gateway_lintel", 5.3f, 2.4f, 1.2f, 4.2f, 0.8f, 1.2f, BlockMaterial.ROOF_CAP, allowWallCover = false),

        // === Front Ruined Low Stone Barrier / Cover Wall (Concept Art Center-Right) ===
        box("front_cover_wall", 1.2f, 0f, 1.8f, 3.4f, 1.4f, 0.85f, BlockMaterial.LOW_COVER, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        box("front_cover_cap", 1.2f, 1.34f, 1.8f, 3.6f, 0.16f, 1.0f, BlockMaterial.ROOF_CAP, allowWallCover = false)
    )

    val grassPatches: List<GrassPatch> = emptyList()

    val braziers: List<BrazierLight> = listOf(
        BrazierLight(x = -4.5f, y = 1.05f, z = 1.8f, phaseOffset = 0.0f),
        BrazierLight(x = 5.2f, y = 1.05f, z = -3.2f, phaseOffset = 1.8f)
    )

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

    // 1 Guard patrolling the courtyard path between the tower and the right hall ruins
    val patrolGuards: List<PatrolGuardDef> = listOf(
        PatrolGuardDef(
            id = 0,
            waypoints = listOf(
                Vec3(1.0f, 0f, 0.5f),
                Vec3(3.8f, 0f, -0.5f),
                Vec3(1.8f, 0f, -2.2f),
                Vec3(-0.5f, 0f, -0.8f)
            ),
            speed = 1.35f,
            viewDistance = 7.6f,
            viewHalfAngleDeg = 40f
        )
    )
}
