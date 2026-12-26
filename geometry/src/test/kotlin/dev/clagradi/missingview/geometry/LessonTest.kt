package dev.clagradi.missingview.geometry

import kotlin.test.*

class LessonTest {
    @Test fun `diagnosis precedes comparison and original witnesses retain identity`() {
        val drawing = Examples.solidOrHollow.drawing
        val original = ProjectionSolver.analyze(drawing)
        val blind = Lesson()
        assertFalse(blind.revealed)
        assertFalse(blind.canRecord(original, 1))
        assertFailsWith<IllegalArgumentException> { blind.test(1, original) }
        var lesson = blind.diagnose(Diagnosis.ONE)
        assertTrue(lesson.feedback(original).startsWith("Not quite."))
        lesson = lesson.test(0, original)
        assertFalse(lesson.canRecord(original, 0))
        assertFalse(lesson.selectDepth().canRecord(original, 1))
        lesson = lesson.selectDepth().test(1, original)
        assertTrue(lesson.canRecord(original, 1))
        lesson = lesson.record(original, 1)
        val measured = drawing.withSection(ProjectionSolver.slice(original.witnessB!!, 1))
        val survivors = ProjectionSolver.analyze(measured)
        assertFalse(ProjectionSolver.matches(original.witnessA, measured))
        assertTrue(ProjectionSolver.matches(original.witnessB!!, measured))
        assertEquals(27, original.witnessA.size)
        assertEquals(26, original.witnessB!!.size)
        assertEquals(Diagnosis.SEVERAL, Diagnosis.of(survivors))
        assertNull(lesson.finalAnswer)
        assertTrue(lesson.reassess(Diagnosis.ONE).feedback(survivors, true).startsWith("Not quite."))
        assertTrue(lesson.reassess(Diagnosis.SEVERAL).feedback(survivors, true).startsWith("Correct."))
    }

    @Test fun `unique and impossible cases need no pretend measurements`() {
        for ((example, verdict) in listOf(Examples.determined to Diagnosis.ONE, Examples.contradiction to Diagnosis.NONE)) {
            val result = ProjectionSolver.analyze(example.drawing)
            assertEquals(verdict, Diagnosis.of(result))
            val lesson = Lesson().diagnose(verdict)
            assertTrue(lesson.feedback(result).startsWith("Correct."))
            assertFalse(lesson.canRecord(result, 0))
            assertFailsWith<IllegalArgumentException> { lesson.test(0, result) }
        }
    }

    @Test fun `projection rays map to exactly their source cell`() {
        val points = ProjectionSolver.analyze(Examples.solidOrHollow.drawing).witnessA
        for (view in View.entries) {
            val ray = RaySelection(view, Cell(1, 1))
            val hits = points.filter(ray::contains)
            assertEquals(3, hits.size)
            assertEquals(setOf(Cell(1, 1)), hits.map { ProjectionSolver.cell(it, view) }.toSet())
        }
        val impossible = ProjectionSolver.analyze(Examples.contradiction.drawing)
        assertTrue(impossible.hull.none(RaySelection(View.FRONT, Cell(0, 1))::contains))
    }
}
