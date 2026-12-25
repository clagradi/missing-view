package dev.clagradi.missingview.geometry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProjectionSolverTest {
    @Test fun `ambiguous full silhouettes have two different exact witnesses`() {
        val drawing = Examples.solidOrHollow.drawing
        val e = ProjectionSolver.analyze(drawing)
        assertTrue(e.ambiguous)
        assertEquals(27, e.witnessA.size)
        assertEquals(26, e.witnessB!!.size)
        assertTrue(Voxel(1, 1, 1) in e.witnessA)
        assertFalse(Voxel(1, 1, 1) in e.witnessB)
        View.entries.forEach { assertEquals(ProjectionSolver.project(e.witnessA, it), ProjectionSolver.project(e.witnessB, it)) }
    }
    @Test fun `thin staircase is unique`() {
        val e = ProjectionSolver.analyze(Examples.determined.drawing)
        assertTrue(e.consistent)
        assertFalse(e.ambiguous)
        assertEquals(6, e.forced.size)
        assertEquals(e.hull, e.forced)
    }
    @Test fun `incompatible marks identify the exact unsupported cell`() {
        val e = ProjectionSolver.analyze(Examples.contradiction.drawing)
        assertFalse(e.consistent)
        assertEquals(listOf(Conflict(View.FRONT, Cell(0, 1), "Front cell (1, 2) has no possible voxel along its ray.")), e.conflicts)
    }
    @Test fun `a middle section rules out the solid witness without pretending all cells are known`() {
        val drawing = Examples.solidOrHollow.drawing
        val original = ProjectionSolver.analyze(drawing)
        val middle = ProjectionSolver.slice(assertNotNull(original.witnessB), 1)
        val revised = drawing.withSection(middle)
        val e = ProjectionSolver.analyze(revised)
        assertTrue(e.consistent)
        assertFalse(ProjectionSolver.matches(original.witnessA, revised))
        assertTrue(ProjectionSolver.matches(original.witnessB, revised))
        assertTrue(Voxel(1, 1, 1) !in e.hull)
        assertTrue(e.ambiguous)
    }
    @Test fun `solver agrees with all 256 possible two by two by two grids`() {
        val voxels = (0..1).flatMap { x -> (0..1).flatMap { y -> (0..1).map { z -> Voxel(x, y, z) } } }
        val grids = (0 until 256).map { bits -> voxels.filterIndexed { i, _ -> bits and (1 shl i) != 0 }.toSet() }
        for (original in grids) {
            val drawing = Drawing(2, View.entries.associateWith { ProjectionSolver.project(original, it) })
            val solutions = grids.filter { ProjectionSolver.matches(it, drawing) }
            val e = ProjectionSolver.analyze(drawing)
            assertTrue(e.consistent)
            assertEquals(solutions.size > 1, e.ambiguous)
            assertEquals(solutions.reduce { a, b -> a intersect b }, e.forced)
            assertTrue(e.witnessA in solutions)
            if (e.witnessB != null) { assertNotEquals(e.witnessA, e.witnessB); assertTrue(e.witnessB in solutions) }
        }
    }

    @Test fun `outer sections agree but the middle section distinguishes the displayed pair`() {
        val e = ProjectionSolver.analyze(Examples.solidOrHollow.drawing)
        for (y in listOf(0, 2)) {
            val c = ProjectionSolver.compareSection(e, y)
            assertEquals(9, c.a.size)
            assertEquals(c.a, c.b)
            assertFalse(c.distinguishesWitnesses)
        }
        val c = ProjectionSolver.compareSection(e, 1)
        assertEquals(9, c.a.size)
        assertEquals(8, c.b!!.size)
        assertEquals(setOf(Cell(1, 1)), c.differences)
        assertTrue(c.distinguishesWitnesses)
    }
    @Test fun `an inconclusive outer section adds evidence without rejecting either displayed witness`() {
        val d = Examples.solidOrHollow.drawing
        val before = ProjectionSolver.analyze(d)
        val revised = d.withSection(ProjectionSolver.slice(before.witnessB!!, 0))
        val after = ProjectionSolver.analyze(revised)
        assertTrue(after.ambiguous)
        assertEquals(9, after.forced.size)
        assertTrue(ProjectionSolver.matches(before.witnessA, revised))
        assertTrue(ProjectionSolver.matches(before.witnessB, revised))
    }
    @Test fun `recording multiple depths preserves every earlier observation`() {
        val original = Examples.solidOrHollow.drawing
        val specimen = ProjectionSolver.analyze(original).witnessB!!
        val lower = original.withSection(ProjectionSolver.slice(specimen, 0))
        val middle = lower.withSection(ProjectionSolver.slice(specimen, 1))
        assertEquals(setOf(0, 1), middle.sections.map { it.y }.toSet())
        val e = ProjectionSolver.analyze(middle)
        assertEquals(17, e.forced.size)
        assertTrue(e.ambiguous)
        assertTrue(ProjectionSolver.matches(specimen, middle))
        val complete = middle.withSection(ProjectionSolver.slice(specimen, 2))
        val determined = ProjectionSolver.analyze(complete)
        assertFalse(determined.ambiguous)
        assertEquals(specimen, determined.forced)
        assertEquals(26, determined.hull.size)
        assertEquals(listOf(0, 2), complete.withoutSection(1).sections.map { it.y })
    }
    @Test fun `section-constrained results agree with independently enumerated small grids`() {
        val voxels = (0..1).flatMap { x -> (0..1).flatMap { y -> (0..1).map { z -> Voxel(x, y, z) } } }
        val grids = (0 until 256).map { bits -> voxels.filterIndexed { i, _ -> bits and (1 shl i) != 0 }.toSet() }
        for (reference in grids) {
            val base = Drawing(2, View.entries.associateWith { ProjectionSolver.project(reference, it) })
            for (depths in listOf(listOf(0), listOf(1), listOf(0, 1))) {
                val d = depths.fold(base) { next, y -> next.withSection(ProjectionSolver.slice(reference, y)) }
                val solutions = grids.filter { ProjectionSolver.matches(it, d) }
                val e = ProjectionSolver.analyze(d)
                assertEquals(solutions.size > 1, e.ambiguous)
                assertEquals(solutions.reduce { a, b -> a intersect b }, e.forced)
                assertTrue(e.witnessA in solutions)
                e.witnessB?.let { assertTrue(it in solutions) }
            }
        }
    }

    @Test fun `out of range input cannot fabricate a verdict`() {
        assertFailsWith<IllegalArgumentException> { Drawing(0, mapOf(View.TOP to emptySet())) }
        assertFailsWith<IllegalArgumentException> { Drawing(3, mapOf(View.TOP to setOf(Cell(3, 0)))) }
        assertFailsWith<IllegalArgumentException> { Drawing(3, emptyMap()) }
        assertFailsWith<IllegalArgumentException> { Drawing(3, mapOf(View.TOP to emptySet()), listOf(Slice(0, emptySet()), Slice(0, emptySet()))) }
    }
}
