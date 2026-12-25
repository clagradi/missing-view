package dev.clagradi.missingview.geometry

/** Integer grid exercises. The cells represent occupancy, not CAD edges or a photograph. */
data class Voxel(val x: Int, val y: Int, val z: Int)

enum class View { FRONT, RIGHT, TOP }
data class Cell(val u: Int, val v: Int)
data class Slice(val y: Int, val occupied: Set<Cell>)
data class Drawing(
    val size: Int,
    val views: Map<View, Set<Cell>>,
    val sections: List<Slice> = emptyList(),
) {
    init {
        require(size in 1..8) { "Use a grid between 1 and 8 cells." }
        require(views.isNotEmpty()) { "At least one projection is required." }
        require(views.values.flatten().all { it.u in 0 until size && it.v in 0 until size })
        require(sections.all { it.y in 0 until size && it.occupied.all { c -> c.u in 0 until size && c.v in 0 until size } })
        require(sections.map { it.y }.distinct().size == sections.size) { "Record only one observation at each depth." }
    }

    fun withSection(slice: Slice) = copy(sections = (sections.filterNot { it.y == slice.y } + slice).sortedBy { it.y })
    fun withoutSection(y: Int) = copy(sections = sections.filterNot { it.y == y })
}

data class Conflict(val view: View, val cell: Cell, val explanation: String)
data class Evidence(
    val hull: Set<Voxel>,
    val forced: Set<Voxel>,
    val witnessA: Set<Voxel>,
    val witnessB: Set<Voxel>?,
    val conflicts: List<Conflict>,
    val suggestedSection: Int?,
) {
    val consistent get() = conflicts.isEmpty()
    val ambiguous get() = consistent && witnessB != null
}

data class SectionComparison(val y: Int, val a: Set<Cell>, val b: Set<Cell>?) {
    val differences: Set<Cell> get() = if (b == null) emptySet() else (a - b) + (b - a)
    val distinguishesWitnesses: Boolean get() = b != null && a != b
}

object ProjectionSolver {
    /** Agreement here means only that this displayed pair survives, not that no information is gained. */
    fun compareSection(evidence: Evidence, y: Int): SectionComparison {
        require(evidence.consistent) { "Inconsistent drawings have no valid witnesses to compare." }
        return SectionComparison(y, slice(evidence.witnessA, y).occupied, evidence.witnessB?.let { slice(it, y).occupied })
    }

    fun cell(voxel: Voxel, view: View): Cell = when (view) {
        View.FRONT -> Cell(voxel.x, voxel.y)
        View.RIGHT -> Cell(voxel.z, voxel.y)
        View.TOP -> Cell(voxel.x, voxel.z)
    }

    fun project(voxels: Set<Voxel>, view: View): Set<Cell> = voxels.map { cell(it, view) }.toSet()

    fun matches(voxels: Set<Voxel>, drawing: Drawing): Boolean =
        drawing.views.all { (view, cells) -> project(voxels, view) == cells } &&
            (drawing.sections.all { slice ->
                voxels.filter { it.y == slice.y }.map { Cell(it.x, it.z) }.toSet() == slice.occupied
            })

    fun analyze(drawing: Drawing): Evidence {
        val hull = buildSet {
            for (x in 0 until drawing.size) for (y in 0 until drawing.size) for (z in 0 until drawing.size) {
                val voxel = Voxel(x, y, z)
                val permitted = drawing.views.all { (view, cells) -> cell(voxel, view) in cells }
                val slicePermits = drawing.sections.all { y != it.y || Cell(x, z) in it.occupied }
                if (permitted && slicePermits) add(voxel)
            }
        }
        val conflicts = drawing.views.flatMap { (view, cells) ->
            val uncovered = cells - project(hull, view)
            uncovered.sortedWith(compareBy({ it.v }, { it.u })).map {
                Conflict(view, it, "${view.name.lowercase().replaceFirstChar(Char::uppercase)} cell (${it.u + 1}, ${it.v + 1}) has no possible voxel along its ray.")
            }
        }.toMutableList()
        drawing.sections.forEach { slice ->
            for (c in slice.occupied) if (Voxel(c.u, slice.y, c.v) !in hull) {
                conflicts.add(Conflict(View.TOP, c, "Section cell (${c.u + 1}, ${c.v + 1}) conflicts with a silhouette."))
            }
        }
        if (conflicts.isNotEmpty()) return Evidence(hull, emptySet(), emptySet(), null, conflicts, null)
        // A voxel is necessary exactly when removing it changes at least one observation.
        val forced = hull.filter { !matches(hull - it, drawing) }.toSet()
        val removable = hull - forced
        // A deletion from the maximal hull is an explicit second witness, without a heuristic verdict.
        val candidate = removable.minWithOrNull(compareBy<Voxel>(
            { kotlin.math.abs(it.x * 2 - drawing.size + 1) + kotlin.math.abs(it.y * 2 - drawing.size + 1) + kotlin.math.abs(it.z * 2 - drawing.size + 1) },
            { it.y }, { it.x }, { it.z },
        ))
        val witnessB = candidate?.let { hull - it }
        check(matches(hull, drawing))
        check(witnessB == null || (witnessB != hull && matches(witnessB, drawing)))
        return Evidence(hull, forced, hull, witnessB, emptyList(), candidate?.y)
    }

    fun slice(voxels: Set<Voxel>, y: Int): Slice =
        Slice(y, voxels.filter { it.y == y }.map { Cell(it.x, it.z) }.toSet())
}
