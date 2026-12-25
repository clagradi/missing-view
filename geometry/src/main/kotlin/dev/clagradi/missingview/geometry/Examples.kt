package dev.clagradi.missingview.geometry

data class Example(val id: String, val title: String, val problem: String, val drawing: Drawing)

object Examples {
    private val full3 = (0..2).flatMap { x -> (0..2).map { Cell(x, it) } }.toSet()
    val solidOrHollow = Example(
        "hidden-centre", "The hidden centre",
        "All three silhouettes agree. Is the middle occupied?",
        Drawing(3, View.entries.associateWith { full3 }),
    )
    private val stair = setOf(Voxel(0, 0, 0), Voxel(1, 0, 0), Voxel(2, 0, 0), Voxel(0, 1, 0), Voxel(1, 1, 0), Voxel(0, 2, 0))
    val determined = Example(
        "one-cell-deep", "One cell deep",
        "A thin staircase has enough information to determine every cell.",
        Drawing(3, View.entries.associateWith { ProjectionSolver.project(stair, it) }),
    )
    val contradiction = Example(
        "contradiction", "One impossible mark",
        "A mark says the block is there. Another view says the entire ray is empty.",
        Drawing(3, mapOf(
            View.FRONT to setOf(Cell(0, 0), Cell(1, 0), Cell(0, 1)),
            View.RIGHT to setOf(Cell(0, 0)),
            View.TOP to setOf(Cell(0, 0), Cell(1, 0)),
        )),
    )
    val all = listOf(solidOrHollow, determined, contradiction)
}
