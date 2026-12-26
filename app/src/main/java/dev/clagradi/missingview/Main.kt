package dev.clagradi.missingview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.dsl.DefaultStage
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import dev.clagradi.missingview.geometry.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal val Ink = Color(0xFF12222D)
internal val Paper = Color(0xFFF0F1EA)
internal val Muted = Color(0xFFA8B8BD)
internal val Teal = Color(0xFF76D5C2)
internal val Amber = Color(0xFFF1B765)
internal val Coral = Color(0xFFF49688)
internal const val WorkspaceScale = 1.6f
internal const val LayerPitch = 0.127f
internal fun workspacePosition(p: Vector3) = Vector3(p.x * WorkspaceScale, 1.6f + (p.y - 1.6f) * WorkspaceScale, -3f + (p.z + 3f) * WorkspaceScale)
private fun depthName(y: Int) = listOf("Lower", "Middle", "Upper")[y]

fun mainApp(scope: SpatialAppScope) = with(scope) {
    DefaultStage { PicoTheme { MissingViewRoom() } }
}

@Composable
private fun MissingViewRoom() {
    var caseIndex by remember { mutableStateOf(0) }
    var inspected by remember { mutableStateOf(false) }
    var exploded by remember { mutableStateOf(false) }
    var plane by remember { mutableStateOf(0f) }
    var observations by remember { mutableStateOf<List<Slice>>(emptyList()) }
    var quarterTurns by remember { mutableStateOf(0) }
    var demo by remember { mutableStateOf(false) }
    var demoStep by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var practice by remember { mutableStateOf(true) }
    var lesson by remember { mutableStateOf(Lesson()) }
    var ray by remember { mutableStateOf<RaySelection?>(null) }
    val depth = plane.roundToInt().coerceIn(0, 2)
    val example = Examples.all[caseIndex]
    val original = remember(caseIndex) { ProjectionSolver.analyze(example.drawing) }
    // Measurements come from one fixed reference specimen, never from a changing hypothesis.
    val specimen = original.witnessB
    val drawing = remember(caseIndex, observations) { example.drawing.copy(sections = observations) }
    val evidence = remember(drawing) { ProjectionSolver.analyze(drawing) }
    val counterexample = if (practice) lesson.counterexample(drawing, original) else null
    val showingC = counterexample != null && lesson.showingC
    val display = if (showingC) original.copy(witnessA = counterexample!!.c, witnessB = counterexample!!.b, forced = evidence.forced) else if (practice) original else evidence
    val differences = if (showingC) counterexample!!.differences else emptySet()
    val retainedDepths = if (counterexample != null) observations.map { it.y }.toSet() else emptySet()
    val blind = practice && !lesson.revealed
    val planning = practice && lesson.revealed && original.ambiguous && !lesson.recorded
    val reassessing = practice && lesson.recorded && lesson.finalAnswer == null
    val tested = lesson.testedDepth == depth
    val comparison = if (display.consistent) ProjectionSolver.compareSection(display, depth) else null
    val recorded = observations.any { it.y == depth }
    val rejectedA = practice && lesson.recorded && !showingC && !ProjectionSolver.matches(original.witnessA, drawing)
    fun chooseCase(index: Int) {
        demo = false; caseIndex = index; observations = emptyList(); inspected = false
        exploded = false; quarterTurns = 0; plane = 0f; lesson = Lesson(); ray = null
    }
    fun moveDepth(value: Float) {
        if (value.roundToInt() != plane.roundToInt()) lesson = lesson.selectDepth()
        plane = value.coerceIn(0f, 2f)
        inspected = !practice || lesson.finalAnswer != null
    }
    fun chooseDepth(y: Int) { demo = false; moveDepth(y.toFloat()) }
    fun chooseRay(view: View) {
        val current = ray
        val cell = if (current?.view == view) {
            val next = (current.cell.v * 3 + current.cell.u + 1) % 9
            Cell(next % 3, next / 3)
        } else evidence.conflicts.firstOrNull { it.view == view }?.cell
            ?: drawing.views.getValue(view).sortedWith(compareBy({ it.v }, { it.u })).firstOrNull() ?: Cell(0, 0)
        ray = RaySelection(view, cell)
    }
    fun answer(value: Diagnosis) {
        if (lesson.recorded) {
            val next = lesson.reassess(value)
            val proof = next.counterexample(drawing, original)
            lesson = next
            if (proof != null) { plane = proof.focus.y.toFloat(); inspected = true; exploded = true; ray = null }
        } else { lesson = lesson.diagnose(value); exploded = original.ambiguous }
    }
    fun reviewProof(show: Boolean) {
        val proof = counterexample ?: return
        lesson = lesson.reviewCounterexample(show)
        plane = (if (show) proof.focus.y else observations.first().y).toFloat()
        inspected = true; ray = null
    }
    LaunchedEffect(demo) {
        if (demo) {
            practice = false; ray = null
            caseIndex = 0; observations = emptyList(); inspected = false; exploded = false; plane = 0f; quarterTurns = 0
            demoStep = 1; delay(8000)
            inspected = true; demoStep = 2; delay(8000)
            demoStep = 3
            for (step in 1..16) { plane = step / 16f; delay(25) }
            exploded = true; delay(7600)
            val reference = ProjectionSolver.analyze(Examples.all[0].drawing).witnessB!!
            observations = listOf(ProjectionSolver.slice(reference, 1)); demoStep = 4; delay(8000)
            caseIndex = 1; observations = emptyList(); inspected = false; exploded = false; demoStep = 5; delay(8000)
            caseIndex = 2; demoStep = 6; delay(8000)
            caseIndex = 0; plane = 0f; inspected = false; demoStep = 0; demo = false
        }
    }
    val scene = remember { DraftingScene().apply {
        root.components.set(TransformComponent().apply {
            setScaleVector(Vector3(WorkspaceScale))
            setPosition(Vector3(0f, 1.6f * (1f - WorkspaceScale), -3f * (1f - WorkspaceScale)))
        })
    } }
    DisposableEffect(Unit) { onDispose { scene.close() } }
    val context = LocalContext.current
    val density = LocalDensity.current
    val length = LocalPhysicalLengthConverter.current
    SpatialView(
        modifier = Modifier.fillMaxSize()
            .pointerInput(scene) {
                detectSpatialDragGesture(
                    context = context,
                    targetedToEntity = TargetEntity.hit(scene.probeHandle),
                    onDragStart = { _, _ -> if ((!practice || lesson.revealed) && caseIndex != 2 && !(practice && lesson.recorded && lesson.finalAnswer == null)) {
                        demo = false; inspected = !practice || lesson.finalAnswer != null; dragging = true
                        android.util.Log.i("MissingViewProbe", "Spatial drag started")
                    } },
                    onDragEnd = { dragging = false; plane = plane.roundToInt().coerceIn(0, 2).toFloat(); android.util.Log.i("MissingViewProbe", "Spatial drag ended at layer ${plane.roundToInt()}") },
                    onDragCancel = { dragging = false; plane = plane.roundToInt().coerceIn(0, 2).toFloat() },
                ) { value ->
                    if (dragging) {
                        val metres = with(density) { length.dpToLength(value.dragAmount.y.toDp(), LengthUnit.Meters) }
                        // Gesture pixels grow downwards; the spatial layer axis grows upwards.
                        moveDepth(plane - metres / (LayerPitch * WorkspaceScale))
                    }
                }
            }
            .pointerInput(scene) {
                detectSpatialTapGesture(context, TargetEntity.any { it.getName().startsWith("section-") || it.getName().startsWith("ray-") }) { tap ->
                    val name = tap.targetEntity?.getName().orEmpty()
                    android.util.Log.i("MissingViewProbe", "Spatial tap on $name")
                    if ((!practice || lesson.revealed) && name.startsWith("ray-")) {
                        val parts = name.split('-')
                        ray = RaySelection(View.valueOf(parts[1]), Cell(parts[2].toInt(), parts[3].toInt()))
                    } else if ((!practice || lesson.revealed) && caseIndex != 2 && !(practice && lesson.recorded && lesson.finalAnswer == null)) {
                        demo = false
                        if (name == "section-probe" && (!practice || lesson.finalAnswer != null)) inspected = !inspected
                        else name.removePrefix("section-stop-").toIntOrNull()?.let { chooseDepth(it) }
                    }
                }
            },
        initial = { content, panels ->
            content.addEntity(scene.root)
            listOf(
                Triple("masthead", Vector3(0f, 2.43f, -3.1f), 3.2f),
                Triple("controls", Vector3(0f, 0.88f, -2.95f), 2.6f),
                Triple("witness-a", Vector3(-0.56f, 1.99f, -2.95f), 2.7f),
                Triple("witness-b", Vector3(0.56f, 1.99f, -2.95f), 2.7f),
                Triple("front-label", Vector3(-1.35f, 1.42f, -3.25f), 2.5f),
                Triple("top-label", Vector3(0f, 1.985f, -3.25f), 1.9f),
                Triple("right-label", Vector3(1.35f, 1.42f, -3.25f), 2.5f),
            ).forEach { (id, position, scale) -> panels.entity(id)?.let { panel ->
                panel.components[TransformComponent::class.java]?.apply {
                    setPosition(workspacePosition(position)); setScaleVector(Vector3(scale * WorkspaceScale))
                }
                content.addEntity(panel)
            } }
            scene.render(drawing, evidence, depth, inspected, exploded, quarterTurns, blind, display, ray, rejectedA, differences, retainedDepths)
            scene.moveProbe(plane)
        },
        update = { _, _ ->
            scene.render(drawing, evidence, depth, inspected, exploded, quarterTurns, blind, display, ray, rejectedA, differences, retainedDepths)
            scene.moveProbe(plane)
        },
        attachments = {
            AttachmentPanel("front-label") { AxisLabel("FRONT / X·Y") }
            AttachmentPanel("top-label") { AxisLabel("TOP / X·Z", true) }
            AttachmentPanel("right-label") { AxisLabel("RIGHT / Z·Y") }
            AttachmentPanel("masthead") {
                Column(Modifier.size(1000.dp, 170.dp).background(Paper).padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("MISSING VIEW  /  THE OBSERVATION LAB", fontSize = 17.sp, color = Color(0xFF216F65))
                    Text(if (blind) "Case 0${caseIndex + 1} · Read the three views" else if (showingC) "B and C · the same evidence" else if (counterexample != null) "Review original A · rejected" else if (reassessing) "A rejected · B survives" else example.title, fontSize = 42.sp, color = Ink)
                    Text(if (blind) "How many shapes fit? Decide before revealing the objects." else if (practice) "Make a prediction. Then test it in space." else "Explore freely · examples regenerate after each measurement.", fontSize = 22.sp, color = Color(0xFF556C73))
                }
            }
            AttachmentPanel("witness-a") {
                if (!blind) {
                    if (!display.consistent) WitnessLabel("${display.hull.size} permitted cells", "Not a complete solution.", Coral)
                    else WitnessLabel(
                        if (showingC) "C / ${counterexample!!.c.size} cells" else if (practice) "A / ${original.witnessA.size} cells" else if (evidence.witnessB == null) "Unique / ${evidence.witnessA.size} cells" else "Maximum / ${evidence.witnessA.size} cells",
                        if (showingC) "VALID · same views and recorded section" else if (rejectedA) "REJECTED by the reference section" else if (practice) "Original anchored hypothesis" else if (evidence.witnessB == null) "Every occupied cell is required." else "Current maximum · recomputed from evidence",
                        if (rejectedA) Coral else Teal,
                    )
                }
            }
            AttachmentPanel("witness-b") {
                if (!blind) WitnessLabel(
                    if (!display.consistent) "No valid shape" else if (practice && original.witnessB != null) "B / ${original.witnessB!!.size} cells" else if (display.witnessB != null) "Alternative / ${display.witnessB!!.size} cells" else "One answer remains",
                    if (!display.consistent) "A mark has no possible source." else if (showingC) "VALID · still the original B" else if (practice && lesson.recorded) "SURVIVES · still the original B" else if (display.witnessB == null) "Same unique shape; no alternative exists." else if (practice) "Original anchored hypothesis" else "Current alternative · recomputed after measurements",
                    if (!display.consistent) Coral else Amber,
                )
            }
            AttachmentPanel("controls") {
                Column(Modifier.size(1120.dp, 390.dp).background(Ink).padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        LabButton("Try without hints", practice) { demo = false; practice = true; chooseCase(caseIndex) }
                        LabButton("Explore freely", !practice) { demo = false; practice = false; inspected = false }
                        for (index in 0..2) LabButton(if (practice) "Case 0${index + 1}" else listOf("Hidden centre", "One solution", "Impossible mark")[index], caseIndex == index) { chooseCase(index) }
                    }
                    val statement = when {
                        blind -> "A mark needs a voxel somewhere on its ray. An empty cell excludes the ray."
                        reassessing -> "A failed the measurement. B survives. Does that prove one shape?"
                        practice && lesson.recorded -> lesson.feedback(evidence, true)
                        practice -> lesson.feedback(original)
                        !evidence.consistent -> evidence.conflicts.first().explanation
                        !evidence.ambiguous -> "One shape satisfies every observation. Every occupied cell is required."
                        !inspected -> "Three views agree. Find a section that can choose between the current examples."
                        recorded -> "This layer is measured. Current examples are regenerated from all evidence."
                        comparison!!.distinguishesWitnesses -> "Current maximum shows ${comparison.a.size} cells; alternative ${comparison.b!!.size}. This plane distinguishes them."
                        else -> "Both show ${comparison!!.a.size} cells. This plane cannot choose between the current examples."
                    }
                    Text(statement, fontSize = 22.sp, color = Paper)
                    if (blind || reassessing) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (value in Diagnosis.entries) LabButton(value.label, false) { answer(value) }
                    }
                    if (planning || !practice || counterexample != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (y in 0..2) LabButton(depthName(y) + if (observations.any { it.y == y }) " · recorded" else "", depth == y, evidence.consistent) { chooseDepth(y) }
                            if (planning) LabButton("Test this plane", tested) { lesson = lesson.test(depth, original); inspected = true }
                            else if (!practice) LabButton(if (demo) "Stop guide" else "Play guide", demo) { demo = !demo }
                            else Text(if (showingC) counterexample!!.measuredSummary else "Recorded section retained", fontSize = 17.sp, color = Teal)
                        }
                    }
                    if (planning) Text(
                        if (!tested) "Choose a plane. Its section stays hidden until you test."
                        else if (comparison!!.distinguishesWitnesses) "Different: A has ${comparison.a.size} cells, B has ${comparison.b!!.size}. Record the reference to reject one."
                        else "Same: both have ${comparison!!.a.size} cells. Both survive. Choose another plane.", fontSize = 18.sp, color = Teal,
                    )
                    if (counterexample != null) Text(
                        if (showingC) "B and C both fit every observation. ${counterexample.caption}" else "Original A is rejected; B survives. The original identities are unchanged.",
                        fontSize = 18.sp, color = Teal,
                    )
                    if (!blind) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            if (!practice || counterexample != null) LabButton(if (inspected) "Whole objects" else "Open section", inspected, evidence.consistent) { demo = false; inspected = !inspected }
                            LabButton(if (exploded) "Close cells" else "Spread cells", exploded, display.consistent) { demo = false; exploded = !exploded }
                            if (planning || !practice) LabButton(if (recorded) "Erase observation" else "Record specimen section", recorded, if (practice) lesson.canRecord(original, depth) else inspected && specimen != null) {
                                demo = false
                                if (practice) lesson = lesson.record(original, depth)
                                observations = if (recorded) drawing.withoutSection(depth).sections else drawing.withSection(ProjectionSolver.slice(specimen!!, depth)).sections
                            }
                            if (counterexample != null) LabButton(if (showingC) "Review rejected A" else "Show valid C", showingC) { reviewProof(!showingC) }
                            LabButton("Turn 90°", false, display.consistent) { demo = false; quarterTurns = (quarterTurns + 1) % 4 }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            for (view in View.entries) LabButton("${view.name.lowercase().replaceFirstChar(Char::uppercase)} ray", ray?.view == view) { chooseRay(view) }
                        }
                        val selected = ray
                        val rayText = selected?.let {
                            val marked = it.cell in drawing.views.getValue(it.view)
                            val hits = evidence.hull.count(it::contains)
                            "${it.label}: " + if (!marked) "empty; all positions excluded." else if (hits == 0) "marked, but every position excluded: contradiction." else "$hits permitted positions; at least one must be occupied."
                        } ?: "Tap a view cell to trace its ray through the volume."
                        Text(rayText, fontSize = 17.sp, color = Teal)
                    }
                    Text(
                        if (demo) "GUIDE $demoStep / 6 · Live native app · Stop at any time"
                        else if (blind) "Objects, counts and verdicts stay hidden until your answer."
                        else if (reassessing) "Original A/B keep their identities. Decide before seeing the remaining uncertainty."
                        else if (!evidence.consistent) "No solution; required/optional counts do not apply."
                        else if (practice && lesson.recorded) "${evidence.forced.size} required · ${evidence.hull.size - evidence.forced.size} optional. Teal: recorded section · Gold: comparison."
                        else if (planning) "A/B stay anchored. Comparing two examples does not prove a unique solution."
                        else "${evidence.forced.size} required · ${evidence.hull.size - evidence.forced.size} still optional / ${observations.size} observation${if (observations.size == 1) "" else "s"} recorded",
                        fontSize = 17.sp, color = Muted,
                    )
                }
            }
        },
    )
}

@Composable
private fun AxisLabel(label: String, compact: Boolean = false) = Text(label, Modifier.size(if (compact) 140.dp else 230.dp, 40.dp), fontSize = 18.sp, color = Ink, textAlign = TextAlign.Center)

@Composable
private fun WitnessLabel(title: String, subtitle: String, accent: Color) {
    Column(Modifier.size(420.dp, 100.dp).background(Ink).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 28.sp, color = accent)
        Text(subtitle, fontSize = 16.sp, color = Paper)
    }
}

@Composable
private fun LabButton(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, colors = ButtonDefaults.buttonColors(
        containerColor = if (selected) Teal else Color(0xFF2A3D47), contentColor = if (selected) Ink else Paper,
    )) { Text(label, fontSize = 19.sp) }
}
