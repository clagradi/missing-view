package dev.clagradi.missingview

import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.math.*
import dev.clagradi.missingview.geometry.*

/** PICO scene content is authored procedurally. No downloaded scene assets are included. */
internal class DraftingScene {
    val root = Entity()
    private val meshes = mutableMapOf<List<Float>, MeshResource>()
    private val materials = mutableMapOf<List<Float>, UnlitMaterial>()
    private val shapes = mutableMapOf<List<Float>, ShapeResource>()
    private val physics = PhysicsMaterialResource().also { it.toGlobal() }
    val probeHandle: Entity
    private val planeFrames = mutableListOf<Entity>()
    private var currentCell = LayerPitch
    init {
        val rail = Entity(); root.addChild(rail)
        box(rail, Vector3(0f, 1.60f, -2.70f), Vector3(0.008f, 0.44f, 0.008f), 0.32f, 0.48f, 0.51f)
        for (y in 0..2) {
            val stop = box(rail, Vector3(0f, 1.60f + (y-1)*LayerPitch, -2.70f), Vector3(0.055f, 0.018f, 0.055f), 0.45f, 0.69f, 0.68f)
            stop.setName("section-stop-$y"); interactive(stop, Vector3(0.09f, 0.06f, 0.08f))
        }
        probeHandle = box(rail, Vector3(0f, 1.60f-LayerPitch, -2.64f), Vector3(0.13f, 0.045f, 0.075f), 0.36f, 0.84f, 0.74f)
        probeHandle.setName("section-probe"); interactive(probeHandle, Vector3(0.17f, 0.10f, 0.13f))
    }
    private var generation: Entity? = null
    private var key: List<Any?>? = null

    fun render(drawing: Drawing, evidence: Evidence, depth: Int, cut: Boolean, exploded: Boolean, turns: Int, hidden: Boolean = false, display: Evidence = evidence, ray: RaySelection? = null, rejectedA: Boolean = false, differences: Set<Voxel> = emptySet(), retainedDepths: Set<Int> = emptySet()) {
        val next = listOf(drawing, depth, cut, exploded, turns, hidden, display, ray, rejectedA, differences, retainedDepths)
        if (key == next) return
        key = next
        generation?.destroy()
        planeFrames.clear()
        val group = Entity()
        generation = group
        root.addChild(group)
        val cell = if (exploded) 0.145f else LayerPitch
        currentCell = cell
        val cubeSize = 0.111f
        box(group, Vector3(0f, 1.65f, -3.65f), Vector3(9f, 5f, 0.02f), 0.94f, 0.95f, 0.91f)
        box(group, Vector3(0f, 1.35f, -3.10f), Vector3(1.85f, 0.018f, 0.86f), 0.76f, 0.82f, 0.76f)
        box(group, Vector3(0f, 1.365f, -3.10f), Vector3(0.004f, 0.009f, 0.73f), 0.34f, 0.49f, 0.52f)
        fun objectAt(points: Set<Voxel>, x: Float, rejected: Boolean = false) {
            val objectRoot = Entity()
            objectRoot.components.set(TransformComponent().apply {
                setPosition(Vector3(x, 1.60f, -2.90f))
                setEulerAngles(EulerAngles(if (cut) 42f else 18f, -28f + turns * 90f, 0f))
            })
            group.addChild(objectRoot)
            val frame = Entity()
            objectRoot.addChild(frame); planeFrames.add(frame)
            val edge = 0.235f
            for (side in listOf(-edge, edge)) {
                val r = if (retainedDepths.isEmpty()) 0.30f else 1f
                val g = if (retainedDepths.isEmpty()) 0.76f else 0.76f
                val b = if (retainedDepths.isEmpty()) 0.67f else 0.25f
                box(frame, Vector3(side, 0f, 0f), Vector3(0.008f, 0.008f, edge*2), r, g, b)
                box(frame, Vector3(0f, 0f, side), Vector3(edge*2, 0.008f, 0.008f), r, g, b)
            }
            for (y in retainedDepths) {
                val recordedY = (y - (drawing.size - 1) / 2f) * cell
                val recordedEdge = 0.25f
                for (side in listOf(-recordedEdge, recordedEdge)) {
                    box(objectRoot, Vector3(side, recordedY, 0f), Vector3(0.006f, 0.006f, recordedEdge * 2), 0.24f, 0.78f, 0.70f)
                    box(objectRoot, Vector3(0f, recordedY, side), Vector3(recordedEdge * 2, 0.006f, 0.006f), 0.24f, 0.78f, 0.70f)
                }
            }
            for (p in differences - points) {
                if (cut && p.y != depth) continue
                val origin = Vector3((p.x - (drawing.size - 1) / 2f) * cell, (p.y - (drawing.size - 1) / 2f) * cell, (p.z - (drawing.size - 1) / 2f) * cell)
                val half = cubeSize / 2
                for (a in listOf(-half, half)) for (b in listOf(-half, half)) {
                    box(objectRoot, Vector3(origin.x, origin.y + a, origin.z + b), Vector3(cubeSize, 0.005f, 0.005f), 1f, 0.76f, 0.25f)
                    box(objectRoot, Vector3(origin.x + a, origin.y, origin.z + b), Vector3(0.005f, cubeSize, 0.005f), 1f, 0.76f, 0.25f)
                    box(objectRoot, Vector3(origin.x + a, origin.y + b, origin.z), Vector3(0.005f, 0.005f, cubeSize), 1f, 0.76f, 0.25f)
                }
            }
            for (p in points) {
                if (cut && p.y != depth) continue
                var vx = p.x - (drawing.size - 1) / 2f
                var vz = p.z - (drawing.size - 1) / 2f
                val forced = p in display.forced
                val hit = ray?.contains(p) == true || p in differences
                val y = (p.y - (drawing.size - 1) / 2f) * cell
                val position = Vector3(vx * cell, y, vz * cell)
                if (hit) box(objectRoot, position, Vector3(cubeSize), 1f, 0.76f, 0.25f)
                else if (rejected) box(objectRoot, position, Vector3(cubeSize), 0.65f, 0.34f, 0.30f)
                else if (forced) box(objectRoot, position, Vector3(cubeSize), 0.35f, 0.79f, 0.70f)
                else box(objectRoot, position, Vector3(cubeSize), 0.91f, 0.62f, 0.30f)
                // Small corner accents preserve the legibility of adjacent unlit cubes.
                box(objectRoot, Vector3(position.x, position.y + cubeSize / 2 + 0.001f, position.z), Vector3(cubeSize * 0.95f, 0.002f, cubeSize * 0.95f), if (hit) 1f else if (forced) 0.62f else 1f, if (hit) 0.90f else if (forced) 0.96f else 0.84f, if (hit) 0.38f else if (forced) 0.86f else 0.53f)
                box(objectRoot, Vector3(position.x + cubeSize/2 + 0.001f, position.y, position.z), Vector3(0.002f, cubeSize*0.95f, cubeSize*0.95f), if (hit) 0.90f else if (forced) 0.20f else 0.68f, if (hit) 0.61f else if (forced) 0.61f else 0.43f, if (hit) 0.12f else if (forced) 0.55f else 0.18f)
            }
            ray?.let {
                val u = (it.cell.u - (drawing.size - 1) / 2f) * cell
                val v = (it.cell.v - (drawing.size - 1) / 2f) * cell
                val length = drawing.size * cell + 0.14f
                val position = when (it.view) { View.FRONT -> Vector3(u, v, 0f); View.RIGHT -> Vector3(0f, v, u); View.TOP -> Vector3(u, 0f, v) }
                val size = when (it.view) { View.FRONT -> Vector3(0.009f, 0.009f, length); View.RIGHT -> Vector3(length, 0.009f, 0.009f); View.TOP -> Vector3(0.009f, length, 0.009f) }
                box(objectRoot, position, size, 1f, 0.76f, 0.25f)
            }
        }
        if (!hidden) {
            if (display.consistent) {
                objectAt(display.witnessA, -0.56f, rejectedA)
                objectAt(display.witnessB ?: display.witnessA, 0.56f)
            } else objectAt(display.hull, -0.56f)
        }
        for ((view, cells) in drawing.views) {
            for (u in 0 until drawing.size) for (v in 0 until drawing.size) {
                val marked = dev.clagradi.missingview.geometry.Cell(u, v) in cells
                val conflict = !hidden && evidence.conflicts.any { it.view == view && it.cell.u == u && it.cell.v == v }
                val q = 0.080f
                val a = (u - (drawing.size - 1) / 2f) * q
                val b = (v - (drawing.size - 1) / 2f) * q
                val position: Vector3
                val size: Vector3
                when (view) {
                    View.FRONT -> { position = Vector3(-1.35f + a, 1.62f + b, -3.25f); size = Vector3(0.072f, 0.072f, 0.008f) }
                    View.RIGHT -> { position = Vector3(1.35f + a, 1.62f + b, -3.25f); size = Vector3(0.072f, 0.072f, 0.008f) }
                    View.TOP -> { position = Vector3(a*0.8f, 2.13f + b*0.8f, -3.25f); size = Vector3(0.058f, 0.058f, 0.008f) }
                }
                val selected = ray?.view == view && ray.cell == Cell(u, v)
                val tile = if (selected) box(group, position, size, 1f, 0.76f, 0.25f)
                else if (conflict) box(group, position, size, 1f, 0.38f, 0.30f)
                else if (marked) box(group, position, size, 0.43f, 0.76f, 0.75f)
                else box(group, position, size, 0.14f, 0.24f, 0.29f)
                if (!hidden) { tile.setName("ray-${view.name}-$u-$v"); interactive(tile, size * 1.15f) }
            }
        }
    }

    fun moveProbe(depth: Float) {
        probeHandle.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 1.60f + (depth-1)*LayerPitch, -2.64f))
        planeFrames.forEach { it.components.set(TransformComponent().apply { setPosition(Vector3(0f, (depth-1)*currentCell, 0f)) }) }
    }

    private fun interactive(entity: Entity, size: Vector3) {
        val shape = shapes.getOrPut(listOf(size.x, size.y, size.z)) { ShapeResource.createBox(size).also { it.toGlobal() } }
        entity.components.set(CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physics))
        entity.components.set(InteractableComponent())
        entity.components.set(HoverEffectComponent())
    }

    private fun box(parent: Entity, position: Vector3, size: Vector3, r: Float, g: Float, b: Float): ModelEntity {
        val mesh = meshes.getOrPut(listOf(size.x, size.y, size.z)) { MeshResource.createBox(size, minOf(size.x, size.y, size.z) * 0.08f).also { it.toGlobal() } }
        val material = materials.getOrPut(listOf(r, g, b)) { UnlitMaterial.create().also { it.setBaseColor(Color4(r, g, b, 1f)); it.toGlobal() } }
        val entity = ModelEntity(mesh, material)
        entity.components.set(TransformComponent().apply { setPosition(position) })
        parent.addChild(entity)
        return entity
    }

    fun close() {
        root.destroy()
        meshes.values.forEach { it.close() }; materials.values.forEach { it.close() }
        shapes.values.forEach { it.close() }; physics.close()
        meshes.clear(); materials.clear(); shapes.clear()
    }
}
