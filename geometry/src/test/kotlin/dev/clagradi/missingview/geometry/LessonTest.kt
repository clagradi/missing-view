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
    @Test fun `C stays hidden until the final decision then disproves a wrong uniqueness answer`() {
        val drawing = Examples.solidOrHollow.drawing
        val original = ProjectionSolver.analyze(drawing)
        var lesson = Lesson()
        assertNull(lesson.counterexample(drawing, original))
        assertFalse(lesson.reviewCounterexample(true).showingC)
        lesson = lesson.diagnose(Diagnosis.SEVERAL)
        assertNull(lesson.counterexample(drawing, original))
        lesson = lesson.test(1, original)
        assertNull(lesson.counterexample(drawing, original))
        lesson = lesson.record(original, 1)
        val measured = drawing.withSection(ProjectionSolver.slice(original.witnessB!!, 1))
        assertNull(lesson.counterexample(measured, original))
        for (answer in Diagnosis.entries) {
            val completed = lesson.reassess(answer)
            assertNotNull(completed.counterexample(measured, original))
            assertTrue(completed.showingC)
            assertEquals(answer == Diagnosis.SEVERAL, completed.feedback(ProjectionSolver.analyze(measured), true).startsWith("Correct."))
        }
    }

    @Test fun `generated C respects views and sections without changing original A or B`() {
        val drawing = Examples.solidOrHollow.drawing
        val original = ProjectionSolver.analyze(drawing)
        val originalA = original.witnessA.toSet()
        val originalB = original.witnessB!!.toSet()
        val measured = drawing.withSection(ProjectionSolver.slice(original.witnessB!!, 1))
        val lesson = Lesson().diagnose(Diagnosis.SEVERAL).test(1, original).record(original, 1).reassess(Diagnosis.ONE)
        val proof = assertNotNull(lesson.counterexample(measured, original))
        assertSame(original.witnessB, proof.b)
        assertEquals(26, proof.b.size)
        assertEquals(25, proof.c.size)
        assertEquals(1, proof.differences.size)
        assertTrue(ProjectionSolver.matches(proof.b, measured))
        assertTrue(ProjectionSolver.matches(proof.c, measured))
        View.entries.forEach { assertEquals(ProjectionSolver.project(proof.b, it), ProjectionSolver.project(proof.c, it)) }
        assertTrue(proof.differences.all { p -> measured.sections.none { it.y == p.y } })
        assertTrue(proof.caption.contains("B occupied; C empty"))
        assertEquals("Recorded Y=2: B 8 / C 8", proof.measuredSummary)
        val review = lesson.reviewCounterexample(false)
        assertFalse(review.showingC)
        assertEquals(proof.c, review.counterexample(measured, original)!!.c)
        assertTrue(review.reviewCounterexample(true).showingC)
        assertEquals(originalA, original.witnessA)
        assertEquals(originalB, original.witnessB)
        assertEquals(27, original.witnessA.size)
    }

    @Test fun `no C exists for unique or inconsistent observations or an excluded B`() {
        val drawing = Examples.solidOrHollow.drawing
        val original = ProjectionSolver.analyze(drawing)
        val lesson = Lesson().diagnose(Diagnosis.SEVERAL).test(1, original).record(original, 1).reassess(Diagnosis.ONE)
        val unique = (0..2).fold(drawing) { d, y -> d.withSection(ProjectionSolver.slice(original.witnessB!!, y)) }
        assertEquals(Diagnosis.ONE, Diagnosis.of(ProjectionSolver.analyze(unique)))
        assertNull(lesson.counterexample(unique, original))
        assertNull(lesson.counterexample(Examples.contradiction.drawing, original))
        val measured = drawing.withSection(ProjectionSolver.slice(original.witnessB!!, 1))
        assertNull(lesson.counterexample(measured, original.copy(witnessB = original.witnessA)))
    }

}
