/*
 * Not part of the original client: 634HD (toolkit 6). The materials of materials.json (HdContent), keyed
 * by 634 texture id: the flowing, unlit fire cape and lava (client.hd.materials), and the water types.
 * The cache texture stays the colour. The table is a uniform block (HdMaterialMaps in hd_material.glsl,
 * binding 1): per slot its glow, its flow map and slide times, the extra scroll, whether the texture is
 * unlit, and its water type. The toolkit passes a draw's slot (GlState.hdMapSlot for emulated draws, the
 * retained scene's material table otherwise). The maps are layers of two GL_TEXTURE_2D_ARRAYs: the glow
 * maps on unit 21, the flow and water maps (the shared materials/flow/ folder) on unit 31.
 *
 * The maps are read from the jar (634hd/materials/<texture>/), or next to the data folder when
 * HdContent reads one (hot reload: they are loaded again when materials.json changes).
 */
package com.jagex.game.runetek5.graphics.hd.scene

import com.jagex.game.runetek5.graphics.hd.content.HdContent
import com.jagex.game.runetek5.graphics.hd.content.HdMaterialProvider
import com.jagex.game.runetek5.graphics.hd.gl.HdGl
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.lwjgl.opengl.GL33C

class HdMaterialMaps {

    companion object {
        const val BINDING: Int = 1
        const val UNIT_GLOW: Int = 21
        const val UNIT_FLOW: Int = 31
        /** The water types' block (HdWaterTypes in hd_material.glsl): 634HD's water surface (HdSettings.water 2). */
        const val BINDING_WATER: Int = 3
        const val MAX_WATER_TYPES: Int = 16
        private const val WATER_TABLE_BYTES: Int = 16 + MAX_WATER_TYPES * 16 * 5
        /** The water maps (materials/flow/): trailing layers of the flow array, whatever the materials use. */
        private val WATER_MAPS: Array<String> = arrayOf("water_normal_map_1.png", "water_foam.png", "water_flow_map.png")
        // three vec4 arrays, well under GL's least block size (16 KB)
        const val MAX_MAPS: Int = 128
        /** The glow maps' size. */
        const val GLOW_SIZE: Int = 256
        /** The flow maps' size (the lava flow map is 128 square). */
        const val FLOW_SIZE: Int = 128
        private const val TABLE_BYTES: Int = MAX_MAPS * 16 * 3
        private const val FLOW_FOLDER: String = "flow"
    }

    private var glowArray: Int = 0
    private var buffer: Int = 0
    private var flowArray: Int = 0
    private var waterBuffer: Int = 0

    private var loadedVersion: Int = -1

    /** Texture id to slot, -1 for none. */
    private var slots: IntArray = IntArray(0)

    /** Bumped whenever the maps are loaded again, for tables that hold slots (HdMaterials). */
    var version: Int = 0
        private set

    /** The maps' bytes on the GPU (for the debug panel and the 512 MB budget). */
    var bytes: Long = 0L
        private set

    fun slotOf(texture: Int): Int = if (texture >= 0 && texture < slots.size) slots[texture] else -1

    /** Loads the maps when materials.json changed, and binds the arrays and table for the frame. */
    fun prepare(content: HdContent) {
        if (loadedVersion != content.version) {
            loadedVersion = content.version
            load(content)
        }
        if (buffer == 0) return
        GL33C.glBindBufferBase(GL33C.GL_UNIFORM_BUFFER, BINDING, buffer)
        GL33C.glBindBufferBase(GL33C.GL_UNIFORM_BUFFER, BINDING_WATER, waterBuffer)
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + UNIT_GLOW)
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D_ARRAY, glowArray)
        GL33C.glBindSampler(UNIT_GLOW, 0)
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + UNIT_FLOW)
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D_ARRAY, flowArray)
        GL33C.glBindSampler(UNIT_FLOW, 0)
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + HdGl.state.activeTextureUnit)
    }

    private fun load(content: HdContent) {
        release()
        // 634HD's own materials are plain textures (HdMaterialProvider): they need no slot
        val materials = content.materials.values.filter { it.texture < HdMaterialProvider.CUSTOM_MATERIALS }.sortedBy { it.texture }.take(MAX_MAPS)
        slots = IntArray((materials.lastOrNull()?.texture ?: -1) + 1) { -1 }
        version++
        if (materials.isEmpty()) return
        // a layer per distinct file
        val glowFiles: List<String> = materials.filter { it.glow != null }.map { it.texture.toString() + "/" + it.glow }
        val flowNames: List<String> = (materials.mapNotNull { it.flowMap } + WATER_MAPS).distinct()
        val waterTypeOf: HashMap<Int, Int> = loadWaterTypes(materials, flowNames)
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + UNIT_GLOW)
        glowArray = loadArray(content, glowFiles, GLOW_SIZE, GL33C.GL_RGBA8)
        flowArray = loadArray(content, flowNames.map { "$FLOW_FOLDER/$it" }, FLOW_SIZE, GL33C.GL_SRGB8_ALPHA8)
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D_ARRAY, 0)
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + HdGl.state.activeTextureUnit)
        val table: ByteBuffer = ByteBuffer.allocateDirect(TABLE_BYTES).order(ByteOrder.nativeOrder())
        for ((slot, m) in materials.withIndex()) {
            slots[m.texture] = slot
            val glow: Int = slot * 16
            table.putFloat(glow, if (m.glow == null) 0.0f else glowFiles.indexOf(m.texture.toString() + "/" + m.glow) + 1.0f).putFloat(glow + 4, m.glowStrength)
                .putFloat(glow + 8, if (m.preserveModelColour) 1.0f else 0.0f)
            val flow: Int = MAX_MAPS * 16 + glow
            table.putFloat(flow, if (m.flowMap == null) 0.0f else flowNames.indexOf(m.flowMap) + 1.0f).putFloat(flow + 4, m.flowStrength)
                .putFloat(flow + 8, if (m.flowDurationU > 0.0f) 1.0f / m.flowDurationU else 0.0f)
                .putFloat(flow + 12, if (m.flowDurationV > 0.0f) 1.0f / m.flowDurationV else 0.0f)
            val extra: Int = MAX_MAPS * 32 + glow
            table.putFloat(extra, m.scrollU).putFloat(extra + 4, m.scrollV).putFloat(extra + 8, if (m.unlit) 1.0f else 0.0f).putFloat(extra + 12, (waterTypeOf[m.texture] ?: 0).toFloat())
        }
        buffer = GL33C.glGenBuffers()
        GL33C.glBindBuffer(GL33C.GL_UNIFORM_BUFFER, buffer)
        GL33C.glBufferData(GL33C.GL_UNIFORM_BUFFER, table, GL33C.GL_STATIC_DRAW)
        GL33C.glBindBuffer(GL33C.GL_UNIFORM_BUFFER, 0)
        println("634HD: " + materials.size + " materials, " + glowFiles.size + " glow maps, " + flowNames.size + " flow maps")
    }

    /**
     * The water types' block (HdWaterTypes): type 0 is WaterDef's defaults (the WATER type), then one per
     * material with a water block, in materials.json's order, at most MAX_WATER_TYPES - 1 of them; the
     * block's first vector names the water maps' layers of the flow array. Returns the type of each water
     * material by texture (hdMapExtra.w; 0 is the default).
     */
    private fun loadWaterTypes(materials: List<HdContent.MaterialDef>, flowNames: List<String>): HashMap<Int, Int> {
        val types: ArrayList<HdContent.WaterDef> = ArrayList()
        types.add(HdContent.WaterDef())
        val typeOf: HashMap<Int, Int> = HashMap()
        for (m in materials) {
            val w: HdContent.WaterDef = m.water ?: continue
            if (types.size >= MAX_WATER_TYPES) {
                System.err.println("634HD: materials.json has more than " + (MAX_WATER_TYPES - 1) + " water types; texture " + m.texture + " takes the default")
                continue
            }
            typeOf[m.texture] = types.size
            types.add(w)
        }
        val table: ByteBuffer = ByteBuffer.allocateDirect(WATER_TABLE_BYTES).order(ByteOrder.nativeOrder())
        table.putFloat(0, flowNames.indexOf(WATER_MAPS[0]).toFloat()).putFloat(4, flowNames.indexOf(WATER_MAPS[1]).toFloat())
            .putFloat(8, flowNames.indexOf(WATER_MAPS[2]).toFloat()).putFloat(12, types.size.toFloat())
        val stride: Int = MAX_WATER_TYPES * 16
        for ((i, w) in types.withIndex()) {
            val at: Int = 16 + i * 16
            putColour(table, at, w.surface, w.opacity)
            putColour(table, at + stride, w.foam, if (w.hasFoam) 1.0f else 0.0f)
            putColour(table, at + stride * 2, w.depth, if (w.flat) 1.0f else 0.0f)
            table.putFloat(at + stride * 3, w.specular).putFloat(at + stride * 3 + 4, w.gloss).putFloat(at + stride * 3 + 8, w.normalStrength).putFloat(at + stride * 3 + 12, w.fresnel)
            table.putFloat(at + stride * 4, w.duration).putFloat(at + stride * 4 + 4, 0.0f).putFloat(at + stride * 4 + 8, 0.0f).putFloat(at + stride * 4 + 12, 0.0f)
        }
        if (waterBuffer == 0) waterBuffer = GL33C.glGenBuffers()
        GL33C.glBindBuffer(GL33C.GL_UNIFORM_BUFFER, waterBuffer)
        table.clear()
        GL33C.glBufferData(GL33C.GL_UNIFORM_BUFFER, table, GL33C.GL_STATIC_DRAW)
        GL33C.glBindBuffer(GL33C.GL_UNIFORM_BUFFER, 0)
        return typeOf
    }

    private fun putColour(table: ByteBuffer, at: Int, rgb: FloatArray, w: Float) {
        table.putFloat(at, rgb[0]).putFloat(at + 4, rgb[1]).putFloat(at + 8, rgb[2]).putFloat(at + 12, w)
    }

    /**
     * An array with a layer per file in [files] (paths under materials/), [size] square in [format] with
     * mipmaps, repeating. A map that cannot be read leaves its layer black (no flow, no glow). Always one
     * layer at least, so the sampler is complete.
     */
    private fun loadArray(content: HdContent, files: List<String>, size: Int, format: Int): Int {
        val array: Int = GL33C.glGenTextures()
        val layers: Int = maxOf(1, files.size)
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D_ARRAY, array)
        GL33C.glTexImage3D(GL33C.GL_TEXTURE_2D_ARRAY, 0, format, size, size, layers, 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, null as ByteBuffer?)
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR_MIPMAP_LINEAR)
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR)
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_REPEAT)
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D_ARRAY, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_REPEAT)
        for (layer in 0 until layers) {
            // a new buffer is all zeroes: the black layer
            val pixels: ByteBuffer = ByteBuffer.allocateDirect(size * size * 4).order(ByteOrder.nativeOrder())
            if (layer < files.size) read(content, files[layer], pixels, size)
            GL33C.glTexSubImage3D(GL33C.GL_TEXTURE_2D_ARRAY, 0, 0, 0, layer, size, size, 1, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, pixels)
        }
        GL33C.glGenerateMipmap(GL33C.GL_TEXTURE_2D_ARRAY)
        bytes += size.toLong() * size * layers * 4L * 4L / 3L
        return array
    }

    /** The map at [path] under materials/ as RGBA into [out], scaled to [size] square; reported if it is missing or unreadable. */
    private fun read(content: HdContent, path: String, out: ByteBuffer, size: Int) {
        try {
            val file: ByteArray? = content.materialFile(path.substringBefore('/'), path.substringAfter('/'))
            var image: java.awt.image.BufferedImage? = if (file == null) null else javax.imageio.ImageIO.read(ByteArrayInputStream(file))
            if (image == null) {
                System.err.println("634HD: materials.json: no image materials/$path")
                return
            }
            if (image.width != size || image.height != size) {
                val scaled = java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB)
                val g = scaled.createGraphics()
                g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC)
                g.drawImage(image, 0, 0, size, size, null)
                g.dispose()
                image = scaled
            }
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val argb: Int = image.getRGB(x, y)
                    out.put((argb shr 16).toByte()).put((argb shr 8).toByte()).put(argb.toByte()).put((argb ushr 24).toByte())
                }
            }
            out.flip()
        } catch (ex: java.io.IOException) {
            System.err.println("634HD: materials/$path: $ex")
        }
    }

    fun release() {
        if (glowArray != 0) GL33C.glDeleteTextures(glowArray)
        glowArray = 0
        if (buffer != 0) GL33C.glDeleteBuffers(buffer)
        buffer = 0
        if (flowArray != 0) GL33C.glDeleteTextures(flowArray)
        flowArray = 0
        if (waterBuffer != 0) GL33C.glDeleteBuffers(waterBuffer)
        waterBuffer = 0
        bytes = 0L
    }
}
