package dev.clagradi.missingview.geometry

/** Regenerates the desktop preview fixtures using the native Kotlin solver. */
fun main() {
    fun cells(values: Set<Cell>) = values.sortedWith(compareBy({ it.u }, { it.v }))
        .joinToString(prefix = "[", postfix = "]") { "[${it.u},${it.v}]" }
    fun voxels(values: Set<Voxel>) = values.sortedWith(compareBy({ it.x }, { it.y }, { it.z }))
        .joinToString(prefix = "[", postfix = "]") { "[${it.x},${it.y},${it.z}]" }
    val cases = Examples.all.map { it to it.drawing }.toMutableList()
    val e = ProjectionSolver.analyze(Examples.solidOrHollow.drawing)
    cases.add(Examples.solidOrHollow.copy(id = "recorded-section", title = "The centre observed") to
        Examples.solidOrHollow.drawing.withSection(ProjectionSolver.slice(e.witnessB!!, 1)))
    println(cases.joinToString(prefix = "[\n", postfix = "\n]", separator = ",\n") { (example, drawing) ->
        val result = ProjectionSolver.analyze(drawing)
        val views = drawing.views.entries.joinToString(prefix = "{", postfix = "}") { (v, c) -> "\"${v.name}\":${cells(c)}" }
        val slices = drawing.sections.joinToString(prefix = "[", postfix = "]") { "{\"y\":${it.y},\"occupied\":${cells(it.occupied)}}" }
        val conflicts = result.conflicts.joinToString(prefix = "[", postfix = "]") { "{\"view\":\"${it.view.name}\",\"cell\":[${it.cell.u},${it.cell.v}]}" }
        """{"id":"${example.id}","title":"${example.title}","problem":"${example.problem}","size":${drawing.size},"views":$views,"sections":$slices,"expected":{"hull":${voxels(result.hull)},"forced":${voxels(result.forced)},"witnessA":${voxels(result.witnessA)},"witnessB":${result.witnessB?.let(::voxels) ?: "null"},"consistent":${result.consistent},"ambiguous":${result.ambiguous},"suggestedSection":${result.suggestedSection ?: "null"},"conflicts":$conflicts}}"""
    })
}
