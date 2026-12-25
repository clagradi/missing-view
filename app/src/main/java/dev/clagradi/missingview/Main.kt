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
import dev.clagradi.missingview.geometry.Examples
import dev.clagradi.missingview.geometry.ProjectionSolver
import dev.clagradi.missingview.geometry.Slice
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
    val depth = plane.roundToInt().coerceIn(0, 2)
    val example = Examples.all[caseIndex]
    val original = remember(caseIndex) { ProjectionSolver.analyze(example.drawing) }
    // Measurements come from one fixed reference specimen, never from a changing hypothesis.
    val specimen = original.witnessB
    val drawing = remember(caseIndex, observations) { example.drawing.copy(sections = observations) }
    val evidence = remember(drawing) { ProjectionSolver.analyze(drawing) }
    val comparison = remember(evidence, depth) {
        if (evidence.consistent) ProjectionSolver.compareSection(evidence, depth) else null
    }
    val recorded = observations.any { it.y == depth }
    fun chooseCase(index: Int) {
        demo = false; caseIndex = index; observations = emptyList(); inspected = false
        exploded = false; quarterTurns = 0; plane = 0f
    }
    fun chooseDepth(y: Int) { demo = false; plane = y.toFloat(); inspected = true }
    LaunchedEffect(demo) {
        if (demo) {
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
                    onDragStart = { _, _ -> if (caseIndex != 2) { demo = false; inspected = true; dragging = true; android.util.Log.i("MissingViewProbe", "Spatial drag started") } },
                    onDragEnd = { dragging = false; plane = plane.roundToInt().coerceIn(0, 2).toFloat(); android.util.Log.i("MissingViewProbe", "Spatial drag ended at layer ${plane.roundToInt()}") },
                    onDragCancel = { dragging = false; plane = plane.roundToInt().coerceIn(0, 2).toFloat() },
                ) { value ->
                    if (caseIndex != 2) {
                        val metres = with(density) { length.dpToLength(value.dragAmount.y.toDp(), LengthUnit.Meters) }
                        // Gesture pixels grow downwards; the spatial layer axis grows upwards.
                        plane = (plane - metres / (LayerPitch * WorkspaceScale)).coerceIn(0f, 2f)
                    }
                }
            }
            .pointerInput(scene) {
                detectSpatialTapGesture(context, TargetEntity.any { it.getName().startsWith("section-") }) { tap ->
                    val name = tap.targetEntity?.getName().orEmpty()
                    android.util.Log.i("MissingViewProbe", "Spatial tap on $name")
                    if (caseIndex != 2) {
                        demo = false
                        if (name == "section-probe") inspected = !inspected
                        else name.removePrefix("section-stop-").toIntOrNull()?.let { plane = it.toFloat(); inspected = true }
                    }
                }
            },
        initial = { content, panels ->
            content.addEntity(scene.root)
            listOf(
                Triple("masthead", Vector3(0f, 2.43f, -3.1f), 3.2f),
                Triple("controls", Vector3(0f, 0.99f, -2.95f), 2.6f),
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
            scene.render(drawing, evidence, depth, inspected, exploded, quarterTurns)
            scene.moveProbe(plane)
        },
        update = { _, _ ->
            scene.render(drawing, evidence, depth, inspected, exploded, quarterTurns)
            scene.moveProbe(plane)
        },
        attachments = {
            AttachmentPanel("front-label") { AxisLabel("FRONT / X·Y") }
            AttachmentPanel("top-label") { AxisLabel("TOP / X·Z", true) }
            AttachmentPanel("right-label") { AxisLabel("RIGHT / Z·Y") }
            AttachmentPanel("masthead") {
                Column(Modifier.size(1000.dp, 170.dp).background(Paper).padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("MISSING VIEW  /  THE OBSERVATION LAB", fontSize = 17.sp, color = Color(0xFF216F65))
                    Text(example.title, fontSize = 46.sp, color = Ink)
                    Text(if (caseIndex == 0) "Compare the hypotheses. Choose what to measure next." else example.problem, fontSize = 22.sp, color = Color(0xFF556C73))
                }
            }
            AttachmentPanel("witness-a") {
                if (evidence.consistent) WitnessLabel("A  /  ${evidence.witnessA.size} cells", "Largest surviving hypothesis", Teal)
                else WitnessLabel("${evidence.hull.size} permitted cells", "None explains every mark.", Coral)
            }
            AttachmentPanel("witness-b") {
                WitnessLabel(
                    if (evidence.witnessB != null) "B  /  ${evidence.witnessB!!.size} cells" else if (evidence.consistent) "One answer remains" else "Conflicting observations",
                    if (evidence.witnessB != null) "Another shape with the same evidence." else if (evidence.consistent) "Every occupied cell is required." else "See the coral mark in the front view.",
                    if (evidence.consistent) Amber else Coral,
                )
            }
            AttachmentPanel("controls") {
                Column(Modifier.size(1120.dp, 310.dp).background(Ink).padding(20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LabButton("Hidden centre", caseIndex == 0) { chooseCase(0) }
                        LabButton("One solution", caseIndex == 1) { chooseCase(1) }
                        LabButton("Impossible mark", caseIndex == 2) { chooseCase(2) }
                        LabButton(if (demo) "Stop guide" else "Play guide", demo) { demo = !demo }
                    }
                    val statement = when {
                        !evidence.consistent -> evidence.conflicts.first().explanation
                        !evidence.ambiguous -> "One shape satisfies every observation. Every cell is required."
                        !inspected -> "Three views agree. Find a section that can choose between A and B."
                        recorded -> "This layer is measured. Other depths can still hide a difference."
                        comparison!!.distinguishesWitnesses -> "A shows ${comparison.a.size} cells; B shows ${comparison.b!!.size}. This plane distinguishes them."
                        else -> "Both show ${comparison!!.a.size} cells. This plane cannot choose between A and B."
                    }
                    Text(statement, fontSize = 25.sp, color = if (!evidence.consistent) Coral else Paper)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (y in 0..2) LabButton(depthName(y) + if (observations.any { it.y == y }) " · recorded" else "", depth == y, evidence.consistent) { chooseDepth(y) }
                        Text(if (dragging) "PROBE MOVING" else "${depthName(depth)} plane · pinch to slide", fontSize = 17.sp, color = Teal)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LabButton(if (inspected) "Whole objects" else "Open section", inspected, evidence.consistent) { demo = false; inspected = !inspected }
                        LabButton(if (exploded) "Close cells" else "Spread cells", exploded, evidence.consistent) { demo = false; exploded = !exploded }
                        LabButton(if (recorded) "Erase observation" else "Record specimen section", recorded, inspected && specimen != null) {
                            demo = false
                            observations = if (recorded) drawing.withoutSection(depth).sections else drawing.withSection(ProjectionSolver.slice(specimen!!, depth)).sections
                        }
                        LabButton("Turn 90°", false, evidence.consistent) { demo = false; quarterTurns = (quarterTurns + 1) % 4 }
                    }
                    Text(
                        if (demo) "GUIDE $demoStep / 6 · Live native app · Stop at any time"
                        else if (!evidence.consistent) "A mark requires a voxel that the other views rule out."
                        else "${evidence.forced.size} required · ${evidence.hull.size - evidence.forced.size} still optional  /  ${observations.size} observation${if (observations.size == 1) "" else "s"} recorded",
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
