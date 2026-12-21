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
    val speed: Float = 1.40f,
    val viewDistance: Float = 7.6f,
    val viewHalfAngleDeg: Float = 22f
)

/**
 * Ruined castle courtyard stealth sandbox matched directly to the isometric concept art:
 *  - Bottom-left cobblestone entrance flanked by low wooden post-and-rail fences
 *  - Left stepped ruined stone wall sloping up toward the central watchtower
 *  - Central tall square climbable watchtower with merlons, handholds, ladder & X-braced scaffolding
 *  - Foreground low stepped ruined wall for crouch-cover & wall-lean play
 *  - Back connecting ruined wall linking the tower to the right hall enclosure
 *  - Right ruined stone hall with open arched doorway (walkable) and east iron portcullis gate
 *  - Wide unobstructed patrol lane for the Viking sentinel (verified mathematically)
 */
object LevelData {
    const val MAP_SCALE = 1.30f
    const val ARENA_HALF_SIZE = 10.5f * MAP_SCALE
    val PLAYER_SPAWN = Vec3(-6.4f * MAP_SCALE, 0f, 6.8f * MAP_SCALE)
    const val PLAYER_SPAWN_YAW = 214f // Facing NE up entry lane toward watchtower & yard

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
        allowWallCover: Boolean = true,
        scaleHoriz: Boolean = true
    ): WorldBlock {
        val sx = if (scaleHoriz) MAP_SCALE else 1f
        val scx = cx * sx
        val scz = cz * sx
        val sw = w * sx
        val sd = d * sx
        return WorldBlock(
            id = id,
            bounds = Aabb(
                scx - sw * 0.5f, minY, scz - sd * 0.5f,
                scx + sw * 0.5f, minY + h, scz + sd * 0.5f
            ),
            material = material,
            climbFaces = climbFaces,
            autoMantle = autoMantle,
            hasLadder = hasLadder,
            allowWallCover = allowWallCover
        )
    }

    val blocks: List<WorldBlock> = listOf(
        // === Subtle Low Outer Perimeter Framing (keeps courtyard silhouette open & readable) ===
        box("wall_north", 0f, 0f, -ARENA_HALF_SIZE, ARENA_HALF_SIZE * 2f + 1.0f, 1.4f, 1.0f, BlockMaterial.STONE_WALL, scaleHoriz = false),
        box("wall_south", 0f, 0f, ARENA_HALF_SIZE, ARENA_HALF_SIZE * 2f + 1.0f, 1.1f, 1.0f, BlockMaterial.LOW_COVER, scaleHoriz = false),
        box("wall_west", -ARENA_HALF_SIZE, 0f, 0f, 1.0f, 1.3f, ARENA_HALF_SIZE * 2f - 1.0f, BlockMaterial.STONE_WALL, scaleHoriz = false),
        box("wall_east", ARENA_HALF_SIZE, 0f, 0f, 1.0f, 1.3f, ARENA_HALF_SIZE * 2f - 1.0f, BlockMaterial.STONE_WALL, scaleHoriz = false),

        // === Bottom-Left Wooden Post-and-Rail Entrance Fences ===
        box("fence_sw_1", -8.3f, 0f, 6.2f, 0.24f, 1.05f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_sw_2", -8.0f, 0f, 4.4f, 0.24f, 1.05f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_sw_rail_1", -8.22f, 0f, 5.75f, 0.28f, 0.96f, 0.95f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_sw_rail_2", -8.08f, 0f, 4.85f, 0.28f, 0.96f, 0.95f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_se_1", -4.4f, 0f, 7.6f, 0.24f, 1.05f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_se_2", -2.5f, 0f, 7.6f, 0.24f, 1.05f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_se_rail", -3.45f, 0f, 7.60f, 1.95f, 0.96f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_sw_return_rail", -8.95f, 0f, 6.20f, 1.25f, 0.96f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("fence_sw_corner_post", -9.50f, 0f, 6.20f, 0.24f, 1.05f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),

        // === Left Stepped Ruined Stone Wall (sloping down toward SW entrance) ===
        box("left_ruin_s1", -6.8f, 0f, 3.4f, 0.90f, 0.95f, 1.10f, BlockMaterial.LOW_COVER, setOf(ClimbFace.WEST, ClimbFace.EAST)),
        box("left_ruin_s2", -6.8f, 0f, 2.3f, 0.90f, 1.65f, 1.10f, BlockMaterial.STONE_WALL),
        box("left_ruin_s3", -6.8f, 0f, 1.1f, 0.90f, 2.40f, 1.30f, BlockMaterial.STONE_WALL),
        box("left_ruin_s4", -6.8f, 0f, -0.2f, 0.90f, 3.10f, 1.30f, BlockMaterial.STONE_WALL),
        box("left_ruin_s5", -6.8f, 0f, -1.5f, 0.90f, 2.25f, 1.30f, BlockMaterial.STONE_WALL),
        // Short broken inner wing near leaning planks
        box("left_ruin_wing", -5.65f, 0f, 2.45f, 1.40f, 1.55f, 0.85f, BlockMaterial.STONE_WALL, setOf(ClimbFace.SOUTH, ClimbFace.NORTH)),

        // === Central Tall Square Stone Watchtower & X-Braced Wooden Scaffolding ===
        box(
            "watch_tower", -3.6f, 0f, -3.2f, 3.4f, 4.3f, 3.4f,
            BlockMaterial.CLIMB_STONE,
            climbFaces = setOf(ClimbFace.SOUTH, ClimbFace.EAST),
            hasLadder = true
        ),
        // Wooden scaffolding deck protruding cleanly to the EAST side of the tower (walk-under clearance!)
        box("scaffold_deck", -1.10f, 3.05f, -3.0f, 1.60f, 0.24f, 2.80f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("scaffold_post_n", -0.42f, 0f, -4.22f, 0.24f, 3.05f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("scaffold_post_s", -0.42f, 0f, -1.78f, 0.24f, 3.05f, 0.24f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),

        // === Foreground-Middle Low Stepped Ruined Cover Wall ===
        box("mid_ruin_w", -2.35f, 0f, 4.95f, 0.90f, 1.05f, 1.30f, BlockMaterial.LOW_COVER, setOf(ClimbFace.WEST, ClimbFace.EAST)),
        box("mid_ruin_c", -1.10f, 0f, 4.35f, 2.20f, 1.60f, 0.90f, BlockMaterial.LOW_COVER, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        box("mid_ruin_e", 0.80f, 0f, 4.35f, 1.60f, 1.05f, 0.90f, BlockMaterial.LOW_COVER, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        box("mid_ruin_rubble", 2.15f, 0f, 4.35f, 1.10f, 0.72f, 0.90f, BlockMaterial.LOW_COVER, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),

        // === Back Connecting Stepped Ruined Wall (tower -> right hall) ===
        box("back_link_1", -0.80f, 0f, -4.75f, 2.20f, 2.65f, 0.90f, BlockMaterial.STONE_WALL),
        box("back_link_2", 1.25f, 0f, -4.75f, 1.90f, 1.80f, 0.90f, BlockMaterial.STONE_WALL),
        box("back_link_3", 2.75f, 0f, -4.75f, 1.10f, 2.70f, 0.90f, BlockMaterial.STONE_WALL),

        // === Right-Side Ruined Stone Hall / Enclosure ===
        box("hall_north", 5.95f, 0f, -5.60f, 5.80f, 3.50f, 0.90f, BlockMaterial.STONE_WALL),
        // West wall facing courtyard with OPEN ARCHED DOORWAY (clear height 2.35m)
        box("hall_west_n", 3.60f, 0f, -4.25f, 0.90f, 3.00f, 2.70f, BlockMaterial.STONE_WALL),
        box("hall_west_s", 3.60f, 0f, 0.55f, 0.90f, 1.55f, 3.30f, BlockMaterial.STONE_WALL),
        box("hall_west_lintel", 3.60f, 2.35f, -2.00f, 0.90f, 0.65f, 1.80f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        // East wall with ARCHED IRON PORTCULLIS GATE
        box("hall_east_n", 8.40f, 0f, -4.20f, 0.90f, 3.50f, 2.80f, BlockMaterial.STONE_WALL),
        box("hall_east_s", 8.40f, 0f, 0.90f, 0.90f, 2.90f, 2.60f, BlockMaterial.STONE_WALL),
        box("hall_east_lintel", 8.40f, 2.45f, -1.60f, 0.90f, 1.05f, 2.40f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        box("hall_east_gate_bars", 8.40f, 0f, -1.60f, 0.28f, 2.45f, 2.40f, BlockMaterial.DARK_STONE, allowWallCover = false),
        // Broken front south wall enclosing the hall yard
        box("hall_south_w", 4.70f, 0f, 2.15f, 2.20f, 1.38f, 0.90f, BlockMaterial.STONE_WALL),
        box("hall_south_e", 7.20f, 0f, 2.15f, 2.80f, 1.85f, 0.90f, BlockMaterial.STONE_WALL)
    )

    val grassPatches: List<GrassPatch> = listOf(
        GrassPatch(cx = -7.6f * MAP_SCALE, cz = 5.4f * MAP_SCALE, radius = 1.6f * MAP_SCALE),
        GrassPatch(cx = -3.6f * MAP_SCALE, cz = 6.9f * MAP_SCALE, radius = 1.5f * MAP_SCALE),
        GrassPatch(cx = -5.6f * MAP_SCALE, cz = -0.7f * MAP_SCALE, radius = 1.1f * MAP_SCALE),
        GrassPatch(cx = -0.1f * MAP_SCALE, cz = -1.0f * MAP_SCALE, radius = 0.85f * MAP_SCALE),
        GrassPatch(cx = 3.0f * MAP_SCALE, cz = 2.6f * MAP_SCALE, radius = 1.15f * MAP_SCALE),
        GrassPatch(cx = 7.9f * MAP_SCALE, cz = 2.9f * MAP_SCALE, radius = 1.25f * MAP_SCALE)
    )

    val braziers: List<BrazierLight> = listOf(
        BrazierLight(x = -5.6f * MAP_SCALE, y = 1.05f, z = 4.1f * MAP_SCALE, phaseOffset = 0.0f),
        BrazierLight(x = 5.8f * MAP_SCALE, y = 1.05f, z = -3.9f * MAP_SCALE, phaseOffset = 1.8f)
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

    // Viking spearman patrolling the wide open courtyard lane between watchtower & hall archway
    val patrolGuards: List<PatrolGuardDef> = listOf(
        PatrolGuardDef(
            id = 0,
            waypoints = listOf(
                Vec3(-3.4f * MAP_SCALE, 0f, 1.3f * MAP_SCALE),
                Vec3(0.4f * MAP_SCALE, 0f, 1.8f * MAP_SCALE),
                Vec3(1.5f * MAP_SCALE, 0f, -0.6f * MAP_SCALE),
                Vec3(1.5f * MAP_SCALE, 0f, -2.8f * MAP_SCALE),
                Vec3(1.5f * MAP_SCALE, 0f, -0.6f * MAP_SCALE),
                Vec3(0.2f * MAP_SCALE, 0f, 1.6f * MAP_SCALE)
            ),
            speed = 1.50f,
            viewDistance = 7.6f * 1.15f,
            viewHalfAngleDeg = 22f
        )
    )
}
