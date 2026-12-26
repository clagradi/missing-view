package dev.clagradi.missingview.geometry

enum class Diagnosis(val label: String) {
    ONE("One shape"), SEVERAL("Several shapes"), NONE("No shape");

    companion object {
        fun of(evidence: Evidence) = when {
            !evidence.consistent -> NONE
            evidence.ambiguous -> SEVERAL
            else -> ONE
        }
    }
}

data class RaySelection(val view: View, val cell: Cell) {
    fun contains(voxel: Voxel) = ProjectionSolver.cell(voxel, view) == cell
    val axis get() = when (view) { View.FRONT -> "Z"; View.RIGHT -> "X"; View.TOP -> "Y" }
    val label get() = "${view.name.lowercase().replaceFirstChar(Char::uppercase)} (${cell.u + 1}, ${cell.v + 1}) · ray along $axis"
}

/** A constructive disproof of uniqueness, retaining the original B identity. */
data class ValidCounterexample(val b: Set<Voxel>, val c: Set<Voxel>, val sections: List<Slice>) {
    init { require(b != c) { "A counterexample must differ from B." } }
    val differences get() = (b - c) + (c - b)
    val focus get() = differences.minWith(compareBy<Voxel>({ it.y }, { it.x }, { it.z }))
    val caption: String get() {
        val p = focus
        return "Highlighted (X=${p.x + 1}, Y=${p.y + 1}, Z=${p.z + 1}): B ${if (p in b) "occupied" else "empty"}; C ${if (p in c) "occupied" else "empty"}. Outside the recorded sections."
    }
    val measuredSummary get() = sections.sortedBy { it.y }.joinToString(" · ") {
        "Recorded Y=${it.y + 1}: B ${ProjectionSolver.slice(b, it.y).occupied.size} / C ${ProjectionSolver.slice(c, it.y).occupied.size}"
    }
}

/** Decisions are separate from inspection. A/B always name the original witnesses. */
data class Lesson(
    val answer: Diagnosis? = null,
    val testedDepth: Int? = null,
    val recorded: Boolean = false,
    val finalAnswer: Diagnosis? = null,
    val showingC: Boolean = false,
) {
    val revealed get() = answer != null
    fun selectDepth() = copy(testedDepth = null)
    fun diagnose(answer: Diagnosis) = if (revealed) this else copy(answer = answer)
    fun test(depth: Int, original: Evidence): Lesson {
        require(revealed && original.ambiguous && !recorded)
        return copy(testedDepth = depth)
    }
    fun canRecord(original: Evidence, depth: Int) = revealed && !recorded && testedDepth == depth &&
        original.ambiguous && ProjectionSolver.compareSection(original, depth).distinguishesWitnesses
    fun record(original: Evidence, depth: Int): Lesson {
        require(canRecord(original, depth))
        return copy(recorded = true)
    }
    fun reassess(answer: Diagnosis) = if (recorded && finalAnswer == null) copy(finalAnswer = answer, showingC = true) else this
    fun reviewCounterexample(show: Boolean) = if (recorded && finalAnswer != null) copy(showingC = show) else this
    fun counterexample(drawing: Drawing, original: Evidence): ValidCounterexample? {
        if (!recorded || finalAnswer == null) return null
        val b = original.witnessB ?: return null
        val remaining = ProjectionSolver.analyze(drawing)
        if (!remaining.consistent || !ProjectionSolver.matches(b, drawing)) return null
        val c = listOfNotNull(remaining.witnessA, remaining.witnessB)
            .firstOrNull { it != b && ProjectionSolver.matches(it, drawing) } ?: return null
        return ValidCounterexample(b, c, drawing.sections)
    }
    fun feedback(actual: Evidence, final: Boolean = false): String {
        val selected = if (final) finalAnswer else answer
        val verdict = Diagnosis.of(actual)
        val text = when (verdict) {
            Diagnosis.ONE -> "One shape satisfies every observation."
            Diagnosis.SEVERAL -> "Several shapes satisfy every observation."
            Diagnosis.NONE -> "No shape can satisfy every observation."
        }
        return if (selected == null) "How many shapes fit these three views?" else
            "${if (selected == verdict) "Correct." else "Not quite."} $text"
    }
}
