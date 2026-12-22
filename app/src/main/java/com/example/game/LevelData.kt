package com.example.game

enum class BlockMaterial {
    STONE_WALL,
    CLIMB_STONE,
    WOOD_CRATE,
    WOOD_BRIDGE,
    LOW_COVER,
    DARK_STONE,
    PILLAR,
    ROOF_CAP,
    BREAKABLE_WALL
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
    val allowWallCover: Boolean = true,
    val breakable: Boolean = false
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
    val viewDistance: Float = 8.2f,
    val viewHalfAngleDeg: Float = 24f
)

/**
 * Prison Block 4 - Stealth Escape (Revised V2)
 * Matched directly to the level design blueprint:
 *  - Bottom: Start Player Cell (1) with bed, chest, doorway north, and Breakable Wall into Cell 7
 *  - Middle-South: Cell Block Corridor flanked by Cells 6, 7 (south) and Cells 11, 12/13 (north)
 *  - East: Guard Room with central table, desk, weapon rack, window to Courtyard, chest, and Prison Keys
 *  - North-Center: Outdoor Courtyard with NW low-cover crate stack, stealth bushes, & NE Watchtower blindspot
 *  - North-East: Elevated stone Watchtower overlooking courtyard
 *  - North-West: Escape Sewer alcove with arched iron Prison Gate & circular Exit Sewer Grate
 *
 * Guard spawns (Red X) & patrol paths (Blue Arrows) follow the user's markup:
 *  - Guard 0 (Courtyard): Spawns north-center east of crates, patrols CCW around crates & courtyard perimeter
 *  - Guard 1 (Guard Room): Spawns SE corner of Guard Room, loops around the table, exits west down the Corridor
 */
object LevelData {
    const val MAP_SCALE = 1.0f

    // Generous outer safety bounds covering Prison Block 4 + enlarged Courtyard + ruined Escape Arena
    const val WORLD_MIN_X = -24.5f
    const val WORLD_MAX_X = 15.0f
    const val WORLD_MIN_Z = -19.0f
    const val WORLD_MAX_Z = 17.5f
    // Kept for legacy ground/sky sizing compatibility
    const val ARENA_HALF_SIZE = 25.0f

    // Start: Player Cell (green star) facing North (-Z) toward doorway into Cell Block Corridor
    val PLAYER_SPAWN = Vec3(-1.40f, 0f, 14.90f)
    const val PLAYER_SPAWN_YAW = 180f

    // Objective coordinates
    val PRISON_KEYS_POS = Vec3(9.05f, 1.05f, 5.80f)
    val SEWER_EXIT_POS = Vec3(-20.40f, 0f, -5.60f)
    const val SEWER_EXIT_RADIUS = 1.30f

    const val BREAKABLE_WALL_ID = "breakable_cell7_wall"

    // Shared heights
    private const val WALL_H = 3.20f
    private const val COURTYARD_WALL_H = 3.60f
    private const val TOWER_H = 5.40f
    private const val WALL_T = 0.70f
    private const val INNER_T = 0.56f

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
        breakable: Boolean = false
    ): WorldBlock {
        return WorldBlock(
            id = id,
            bounds = Aabb(
                cx - w * 0.5f, minY, cz - d * 0.5f,
                cx + w * 0.5f, minY + h, cz + d * 0.5f
            ),
            material = material,
            climbFaces = climbFaces,
            autoMantle = autoMantle,
            hasLadder = hasLadder,
            allowWallCover = allowWallCover,
            breakable = breakable
        )
    }

    /** Convenience helper from exact min/max X and Z bounds. */
    private fun span(
        id: String,
        minX: Float,
        maxX: Float,
        minY: Float,
        maxY: Float,
        minZ: Float,
        maxZ: Float,
        material: BlockMaterial,
        climbFaces: Set<ClimbFace> = emptySet(),
        autoMantle: Boolean = true,
        hasLadder: Boolean = false,
        allowWallCover: Boolean = true,
        breakable: Boolean = false
    ): WorldBlock {
        return WorldBlock(
            id = id,
            bounds = Aabb(minX, minY, minZ, maxX, maxY, maxZ),
            material = material,
            climbFaces = climbFaces,
            autoMantle = autoMantle,
            hasLadder = hasLadder,
            allowWallCover = allowWallCover,
            breakable = breakable
        )
    }

    val blocks: List<WorldBlock> = listOf(
        // =========================================================================
        // 1. PLAYER CELL (1) — X: [-3.9, +2.3], Z: [+11.2, +16.0]
        // =========================================================================
        span("cell1_west", -4.6f, -3.9f, 0f, WALL_H, 10.6f, 16.7f, BlockMaterial.STONE_WALL),
        span("cell1_east", 2.3f, 3.0f, 0f, WALL_H, 10.6f, 16.7f, BlockMaterial.STONE_WALL),
        span("cell1_south", -4.6f, 3.0f, 0f, WALL_H, 16.0f, 16.7f, BlockMaterial.STONE_WALL),
        // North wall split: west segment, Player Cell doorway [-2.4..-0.4], center pillar, Breakable Wall [+0.1..+1.9], east stub
        span("cell1_north_w", -4.6f, -2.4f, 0f, WALL_H, 10.6f, 11.2f, BlockMaterial.STONE_WALL),
        span("cell1_door_lintel", -2.4f, -0.4f, 2.35f, WALL_H, 10.6f, 11.2f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("cell1_door_bars", -2.4f, -0.4f, 0f, 2.35f, 10.78f, 11.02f, BlockMaterial.DARK_STONE, allowWallCover = false),
        span("cell1_north_mid", -0.4f, 0.1f, 0f, WALL_H, 10.6f, 11.2f, BlockMaterial.PILLAR),
        span(
            BREAKABLE_WALL_ID, 0.1f, 1.9f, 0f, 2.45f, 10.6f, 11.2f,
            BlockMaterial.BREAKABLE_WALL, allowWallCover = false, breakable = true
        ),
        span("cell1_break_lintel", 0.1f, 1.9f, 2.45f, WALL_H, 10.6f, 11.2f, BlockMaterial.STONE_WALL, allowWallCover = false),
        span("cell1_north_e", 1.9f, 3.0f, 0f, WALL_H, 10.6f, 11.2f, BlockMaterial.STONE_WALL),

        // Player Cell interior props
        box("cell1_cot_w", -3.40f, 0f, 14.35f, 0.90f, 0.56f, 2.00f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("cell1_cot_nw", -3.05f, 0f, 11.75f, 1.55f, 0.52f, 0.78f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("cell1_chest", 1.65f, 0f, 15.25f, 0.88f, 0.66f, 0.68f, BlockMaterial.WOOD_CRATE, allowWallCover = false),

        // =========================================================================
        // 2. CELL BLOCK OUTER SHELL & CELLS 6, 7, 11, 12/13
        //    Corridor spans Z: [+4.6, +7.6], X: [-5.2, +3.6]
        // =========================================================================
        // West outer wall spanning Cells 6, Corridor, Cell 11
        span("block_west_wall", -5.9f, -5.2f, 0f, WALL_H, 0.6f, 11.2f, BlockMaterial.STONE_WALL),
        // Cell 6 south outer wall (Z: 10.6..11.2) — seals Cell 6 completely
        span("cell6_south", -5.2f, -2.4f, 0f, WALL_H, 10.6f, 11.2f, BlockMaterial.STONE_WALL),
        // Cell 6 east wall separating from entry hall [-2.5..-2.0] — aligned flush with cell1_north_w!
        span("cell6_east", -2.9f, -2.4f, 0f, WALL_H, 7.6f, 10.6f, BlockMaterial.STONE_WALL),
        // Cell 6 north wall with doorway [-4.6..-3.1]
        span("cell6_north_w", -5.2f, -4.6f, 0f, WALL_H, 7.6f, 8.15f, BlockMaterial.STONE_WALL),
        span("cell6_north_e", -3.1f, -2.4f, 0f, WALL_H, 7.6f, 8.15f, BlockMaterial.STONE_WALL),
        span("cell6_door_lintel", -4.6f, -3.1f, 2.35f, WALL_H, 7.6f, 8.15f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("cell6_door_bars", -4.6f, -3.1f, 0f, 2.35f, 7.75f, 7.99f, BlockMaterial.DARK_STONE, allowWallCover = false),

        // Cell 7 west wall (east edge of entry hall from Player Cell)
        span("cell7_west", -0.4f, 0.1f, 0f, WALL_H, 7.6f, 10.6f, BlockMaterial.STONE_WALL),
        // Cell 7 east wall (south of corridor)
        span("cell7_east", 2.3f, 2.9f, 0f, WALL_H, 7.6f, 10.6f, BlockMaterial.STONE_WALL),
        // Cell 7 south wall behind guard room south corridor? Closed by cell1_north_mid/breakable/cell1_north_e above
        // Cell 7 north wall with doorway [+0.4..+1.9]
        span("cell7_north_w", 0.1f, 0.4f, 0f, WALL_H, 7.6f, 8.15f, BlockMaterial.STONE_WALL),
        span("cell7_north_e", 1.9f, 2.9f, 0f, WALL_H, 7.6f, 8.15f, BlockMaterial.STONE_WALL),
        span("cell7_door_lintel", 0.4f, 1.9f, 2.35f, WALL_H, 7.6f, 8.15f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        // Short lower closing wall between Cell 7 east wall and Guard Room west wall at Z = 10.4
        span("corridor_se_close", 2.9f, 3.6f, 0f, WALL_H, 10.0f, 10.6f, BlockMaterial.STONE_WALL),

        // Cell 11 (NW upper cell) X: [-5.2..-2.5], Z: [+1.4..+4.6]
        span("cell11_east", -2.5f, -2.0f, 0f, WALL_H, 1.4f, 4.6f, BlockMaterial.STONE_WALL),
        span("cell11_south_w", -5.2f, -4.6f, 0f, WALL_H, 4.05f, 4.6f, BlockMaterial.STONE_WALL),
        span("cell11_south_e", -3.1f, -2.0f, 0f, WALL_H, 4.05f, 4.6f, BlockMaterial.STONE_WALL),
        span("cell11_door_lintel", -4.6f, -3.1f, 2.35f, WALL_H, 4.05f, 4.6f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("cell11_door_bars", -4.6f, -3.1f, 0f, 2.35f, 4.20f, 4.44f, BlockMaterial.DARK_STONE, allowWallCover = false),

        // Cell 12/13 (N upper cell) X: [-2.0..+0.4], Z: [+1.4..+4.6]
        span("cell12_east", 0.2f, 0.75f, 0f, WALL_H, 1.4f, 4.6f, BlockMaterial.STONE_WALL),
        span("cell12_south_w", -2.0f, -1.6f, 0f, WALL_H, 4.05f, 4.6f, BlockMaterial.STONE_WALL),
        span("cell12_south_e", -0.1f, 0.75f, 0f, WALL_H, 4.05f, 4.6f, BlockMaterial.STONE_WALL),
        span("cell12_door_lintel", -1.6f, -0.1f, 2.35f, WALL_H, 4.05f, 4.6f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("cell12_door_bars", -1.6f, -0.1f, 0f, 2.35f, 4.20f, 4.44f, BlockMaterial.DARK_STONE, allowWallCover = false),

        // =========================================================================
        // 3. GUARD ROOM / PRISON KEYS — X: [+4.2, +10.2], Z: [+1.4, +10.4]
        // =========================================================================
        // West wall separating Guard Room from Corridor / Main Hall, with doorway Z: [+5.1..+7.3]
        span("guardroom_west_n", 3.6f, 4.2f, 0f, WALL_H, 1.4f, 5.1f, BlockMaterial.STONE_WALL),
        span("guardroom_west_s", 3.6f, 4.2f, 0f, WALL_H, 7.3f, 10.6f, BlockMaterial.STONE_WALL),
        span("guardroom_door_lintel", 3.6f, 4.2f, 2.35f, WALL_H, 5.1f, 7.3f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        // East outer wall of Guard Room
        span("guardroom_east", 10.2f, 10.9f, 0f, WALL_H, 0.6f, 11.0f, BlockMaterial.STONE_WALL),
        // South outer wall of Guard Room
        span("guardroom_south", 3.6f, 10.9f, 0f, WALL_H, 10.4f, 11.0f, BlockMaterial.STONE_WALL),

        // Guard Room interior furniture (clear wide patrol lane around the table!)
        box("gr_table", 6.65f, 0f, 4.45f, 1.50f, 0.84f, 1.25f, BlockMaterial.WOOD_BRIDGE, allowWallCover = true),
        box("gr_chair_n", 6.65f, 0f, 3.68f, 0.48f, 0.50f, 0.44f, BlockMaterial.WOOD_CRATE, allowWallCover = false),
        box("gr_chair_s", 6.65f, 0f, 5.26f, 0.48f, 0.50f, 0.44f, BlockMaterial.WOOD_CRATE, allowWallCover = false),
        box("gr_desk_ne", 9.45f, 0f, 2.15f, 1.35f, 0.88f, 1.15f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        box("gr_rack_e", 9.85f, 0f, 7.90f, 0.56f, 1.80f, 1.95f, BlockMaterial.WOOD_CRATE, allowWallCover = false),
        box("gr_cabinet_sw", 5.20f, 0f, 9.95f, 1.65f, 1.05f, 0.72f, BlockMaterial.DARK_STONE, allowWallCover = false),
        box("gr_chest_se", 8.05f, 0f, 9.98f, 1.20f, 0.72f, 0.68f, BlockMaterial.WOOD_CRATE, allowWallCover = false),
        // Small wooden key table/shelf pedestal against East wall right beneath spinning Prison Keys
        box("gr_keys_pedestal", 9.65f, 0f, 5.80f, 0.82f, 0.82f, 0.82f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),

        // =========================================================================
        // 4. COURTYARD DIVIDER WALL (between Cells/Guard Room & Enlarged Courtyard)
        //    Open Main Hall Entrance: X: [+0.75, +3.60] (2.85m wide!)
        //    Guard Room Barred Window: X: [+5.80, +8.10], Y: [1.05..2.25]
        // =========================================================================
        span("div_wall_cells", -7.5f, 0.75f, 0f, COURTYARD_WALL_H, 0.6f, 1.4f, BlockMaterial.STONE_WALL),
        span("div_wall_hall_lintel", 0.75f, 3.6f, 2.65f, COURTYARD_WALL_H, 0.6f, 1.4f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("div_wall_gr_w", 3.6f, 5.8f, 0f, COURTYARD_WALL_H, 0.6f, 1.4f, BlockMaterial.STONE_WALL),
        span("div_wall_gr_win_sill", 5.8f, 8.1f, 0f, 1.05f, 0.6f, 1.4f, BlockMaterial.LOW_COVER, setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        span("div_wall_gr_win_lintel", 5.8f, 8.1f, 2.25f, COURTYARD_WALL_H, 0.6f, 1.4f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("div_wall_gr_e", 8.1f, 13.3f, 0f, COURTYARD_WALL_H, 0.6f, 1.4f, BlockMaterial.STONE_WALL),

        // =========================================================================
        // 5. ENLARGED COURTYARD (~40% larger) — X: [-6.8, +12.6], Z: [-14.2, +0.6]
        // =========================================================================
        span("court_north_w", -7.5f, 10.2f, 0f, COURTYARD_WALL_H, -15.0f, -14.2f, BlockMaterial.STONE_WALL),
        span("court_north_e", 10.2f, 13.3f, 0f, COURTYARD_WALL_H, -15.0f, -14.2f, BlockMaterial.STONE_WALL),
        span("court_east", 12.6f, 13.3f, 0f, COURTYARD_WALL_H, -14.2f, 0.6f, BlockMaterial.STONE_WALL),
        // West wall with wide archway Z: [-9.8..-5.4] into the Ruined Castle Escape Arena
        span("court_west_s", -7.5f, -6.8f, 0f, COURTYARD_WALL_H, -5.4f, 0.6f, BlockMaterial.STONE_WALL),
        span("court_west_n", -7.5f, -6.8f, 0f, COURTYARD_WALL_H, -15.0f, -9.8f, BlockMaterial.STONE_WALL),
        span("court_sewer_lintel", -7.5f, -6.8f, 2.65f, COURTYARD_WALL_H, -9.8f, -5.4f, BlockMaterial.ROOF_CAP, allowWallCover = false),

        // Courtyard Low Cover Crate Stack (NW-Center, crouch-cover & climbable!)
        box("crate_1", -1.45f, 0f, -8.35f, 1.18f, 1.02f, 1.18f, BlockMaterial.WOOD_CRATE, setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)),
        box("crate_2", -2.58f, 0f, -7.85f, 0.98f, 0.92f, 0.98f, BlockMaterial.WOOD_CRATE, setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)),
        box("crate_3", -1.12f, 0f, -7.12f, 0.94f, 0.88f, 0.94f, BlockMaterial.WOOD_CRATE, setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)),
        box("crate_top", -1.52f, 1.02f, -8.32f, 0.82f, 0.72f, 0.82f, BlockMaterial.WOOD_CRATE, setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)),
        box("crate_side", -2.42f, 0f, -8.92f, 0.96f, 0.96f, 0.96f, BlockMaterial.WOOD_CRATE, setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)),

        // =========================================================================
        // 6. NE WATCHTOWER (projects above NE corner of enlarged Courtyard)
        // =========================================================================
        span(
            "watch_tower", 10.6f, 14.8f, 0f, TOWER_H, -18.2f, -13.8f,
            BlockMaterial.CLIMB_STONE,
            climbFaces = setOf(ClimbFace.SOUTH, ClimbFace.WEST),
            hasLadder = true
        ),

        // =========================================================================
        // 7. ESCAPE ARENA (Replaced with previous ruined castle courtyard map!)
        //    X: [-23.0, -7.5], Z: [-14.2, -1.2] — open-air ruin housing the Escape Trap
        // =========================================================================
        span("esc_west", -23.7f, -23.0f, 0f, COURTYARD_WALL_H, -15.0f, -0.4f, BlockMaterial.STONE_WALL),
        span("esc_south", -23.7f, -6.8f, 0f, COURTYARD_WALL_H, -1.2f, -0.4f, BlockMaterial.STONE_WALL),
        span("esc_north", -23.7f, -7.5f, 0f, COURTYARD_WALL_H, -15.0f, -14.2f, BlockMaterial.STONE_WALL),
        // Iconic climbable stone tower with ladder & adjacent timber scaffold deck
        span(
            "esc_tower", -18.4f, -14.4f, 0f, 5.20f, -12.8f, -8.8f,
            BlockMaterial.CLIMB_STONE,
            climbFaces = setOf(ClimbFace.SOUTH, ClimbFace.WEST),
            hasLadder = true
        ),
        span("esc_scaffold_deck", -14.4f, -11.9f, 2.90f, 3.08f, -12.4f, -9.4f, BlockMaterial.WOOD_BRIDGE, allowWallCover = false),
        // Stepping parkour stone blocks & low cover ruin walls from the previous arena
        span("esc_step_1", -19.9f, -18.6f, 0f, 0.95f, -9.2f, -7.8f, BlockMaterial.CLIMB_STONE, climbFaces = setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)),
        span("esc_step_2", -20.0f, -18.6f, 0f, 1.90f, -11.2f, -9.4f, BlockMaterial.CLIMB_STONE, climbFaces = setOf(ClimbFace.NORTH, ClimbFace.SOUTH, ClimbFace.WEST, ClimbFace.EAST)),
        span("esc_cover_mid", -13.6f, -10.6f, 0f, 1.15f, -5.4f, -4.6f, BlockMaterial.LOW_COVER, climbFaces = setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        span("esc_cover_sw", -21.2f, -18.8f, 0f, 1.15f, -3.4f, -2.6f, BlockMaterial.LOW_COVER, climbFaces = setOf(ClimbFace.NORTH, ClimbFace.SOUTH)),
        span("esc_pillar_ne", -10.2f, -9.0f, 0f, 3.60f, -13.0f, -11.8f, BlockMaterial.PILLAR),

        // =========================================================================
        // 8. SOLID ROOFS / CEILINGS (Cell Block, Player Cell, Guard Room)
        //    Courtyard and Ruined Escape Arena stay open-air to the moonlit sky.
        // =========================================================================
        span("roof_cell1", -4.6f, 3.0f, WALL_H, WALL_H + 0.35f, 10.6f, 16.7f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("roof_cell_block", -5.9f, 3.6f, WALL_H, WALL_H + 0.35f, 0.6f, 11.2f, BlockMaterial.ROOF_CAP, allowWallCover = false),
        span("roof_guard_room", 3.6f, 10.9f, WALL_H, WALL_H + 0.35f, 0.6f, 11.0f, BlockMaterial.ROOF_CAP, allowWallCover = false)
    )

    // Functional Stealth Bushes (crouching inside grants HIDDEN concealment!)
    val grassPatches: List<GrassPatch> = listOf(
        // SW Courtyard Stealth Bushes
        GrassPatch(cx = -5.45f, cz = -0.85f, radius = 1.50f),
        GrassPatch(cx = -5.15f, cz = -2.85f, radius = 1.35f),
        GrassPatch(cx = -3.10f, cz = -0.65f, radius = 1.25f),
        // SE Courtyard entry edge bush
        GrassPatch(cx = 5.80f, cz = -0.45f, radius = 1.20f),
        // East Watchtower Blindspot Stealth Bushes
        GrassPatch(cx = 11.20f, cz = -1.25f, radius = 1.40f),
        GrassPatch(cx = 11.20f, cz = -4.35f, radius = 1.35f),
        GrassPatch(cx = 11.25f, cz = -7.85f, radius = 1.25f),
        // North Courtyard Wall bushes
        GrassPatch(cx = 2.40f, cz = -12.95f, radius = 1.35f),
        GrassPatch(cx = 5.10f, cz = -13.05f, radius = 1.15f),
        // Ruined Escape Arena stealth bushes (around tower & scaffold base)
        GrassPatch(cx = -13.10f, cz = -8.40f, radius = 1.25f),
        GrassPatch(cx = -18.90f, cz = -12.50f, radius = 1.20f),
        GrassPatch(cx = -11.40f, cz = -2.40f, radius = 1.15f)
    )

    // Warm iron braziers (8 dynamic point lights — clear of all patrol lanes)
    val braziers: List<BrazierLight> = listOf(
        BrazierLight(x = -4.85f, y = 1.05f, z = 6.10f, phaseOffset = 0.0f),    // Corridor west end
        BrazierLight(x = 4.68f, y = 1.05f, z = 1.95f, phaseOffset = 1.3f),     // Guard Room NW
        BrazierLight(x = 4.25f, y = 1.05f, z = -0.45f, phaseOffset = 2.4f),    // Courtyard SE entry
        BrazierLight(x = -13.10f, y = 1.05f, z = -3.60f, phaseOffset = 3.7f),  // Escape Arena ruin center
        BrazierLight(x = 1.75f, y = 1.05f, z = 11.85f, phaseOffset = 0.8f),    // Player Cell 1 (door & cracked wall)
        BrazierLight(x = 9.55f, y = 1.05f, z = 4.10f, phaseOffset = 2.1f),     // Guard Room East (table & keys)
        BrazierLight(x = -5.65f, y = 1.05f, z = -10.80f, phaseOffset = 4.5f),  // Courtyard NW (crates & archway)
        BrazierLight(x = 6.60f, y = 1.05f, z = -13.20f, phaseOffset = 5.3f)    // Courtyard North wall
    )

    val brazierColliders: List<Aabb> = braziers.map { br ->
        Aabb(
            minX = br.x - 0.26f,
            minY = br.y - 1.05f,
            minZ = br.z - 0.26f,
            maxX = br.x + 0.26f,
            maxY = br.y + 0.14f,
            maxZ = br.z + 0.26f
        )
    }

    // Three guards: Courtyard (0), Guard Room/Corridor (1), and Ruined Escape Arena (2)
    val patrolGuards: List<PatrolGuardDef> = listOf(
        // Guard 0: Enlarged Courtyard sentinel (CCW loop around crates & yard perimeter)
        PatrolGuardDef(
            id = 0,
            waypoints = listOf(
                Vec3(3.40f, 0f, -9.80f),   // North-center east of crates
                Vec3(-0.40f, 0f, -11.90f), // NW north of crates
                Vec3(-4.80f, 0f, -8.50f),  // West of crates near archway
                Vec3(-4.20f, 0f, -2.60f),  // SW above stealth bushes
                Vec3(8.80f, 0f, -2.60f),   // SE across yard
                Vec3(9.10f, 0f, -8.60f)    // East inside watchtower blindspot
            ),
            speed = 1.55f,
            viewDistance = 8.4f,
            viewHalfAngleDeg = 34f
        ),
        // Guard 1: Guard Room / Corridor sentinel (loops table -> exits west into Corridor)
        PatrolGuardDef(
            id = 1,
            waypoints = listOf(
                Vec3(8.35f, 0f, 8.20f),  // SE Guard Room spawn
                Vec3(8.12f, 0f, 2.55f),  // North along east side of table
                Vec3(5.05f, 0f, 2.55f),  // West around north side of table
                Vec3(5.05f, 0f, 6.20f),  // South toward Guard Room doorway
                Vec3(2.15f, 0f, 6.20f),  // Exit doorway into Main Hall
                Vec3(-3.75f, 0f, 6.20f), // Patrol West down Cell Block Corridor
                Vec3(2.15f, 0f, 6.20f),  // Return East along Corridor
                Vec3(5.05f, 0f, 6.20f),  // Re-enter Guard Room
                Vec3(5.05f, 0f, 2.55f),  // Around west/north side of table
                Vec3(8.12f, 0f, 2.55f)   // Back to east side
            ),
            speed = 1.45f,
            viewDistance = 7.8f,
            viewHalfAngleDeg = 34f
        ),
        // Guard 2: Ruined Escape Arena sentinel (guards the tower, stepping stones, and Escape Trap)
        PatrolGuardDef(
            id = 2,
            waypoints = listOf(
                Vec3(-10.80f, 0f, -7.20f), // East near archway
                Vec3(-17.20f, 0f, -6.80f), // South of ruined tower & ladder
                Vec3(-21.20f, 0f, -5.80f), // Beside the Escape Trap
                Vec3(-17.20f, 0f, -4.60f), // South-center lane
                Vec3(-15.00f, 0f, -2.60f), // South clear lane
                Vec3(-10.00f, 0f, -3.20f)  // SE corner return
            ),
            speed = 1.48f,
            viewDistance = 8.2f,
            viewHalfAngleDeg = 34f
        )
    )
}
