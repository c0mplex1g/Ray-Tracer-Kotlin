package gui

import camera.Camera
import hittable.HittableList
import hittable.shape.Quadrilateral.Companion.box
import hittable.shape.Sphere
import material.Dielectric
import material.DiffuseLight
import material.Lambertian
import material.Metal
import scenes.SceneSpec
import scenes.findSpecByName
import scenes.predefinedScenes
import utils.Color
import utils.Vec3
import java.awt.*
import java.awt.Color as AWTColor
import java.awt.event.*
import java.awt.image.BufferedImage
import java.util.Locale
import javax.swing.*
import javax.swing.border.*
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Paths

/**
 * A simple scene builder GUI for the Kotlin ray tracer.
 *
 * Layout:
 *   TOP    : image size & render settings
 *   LEFT   : add-object form + scene object list
 *   RIGHT  : camera settings + rendered image (prominent, resizes with window)
 *   BOTTOM : predefined scene dropdown, save/load, render button, status
 *
 * The renderer runs on a background thread so the window stays responsive.
 */
object SceneGui {

    private const val DEFAULT_WIDTH = 800
    private const val DEFAULT_HEIGHT = 450
    private const val DEFAULT_SAMPLES = 100
    private const val DEFAULT_MAX_DEPTH = 50

    private enum class Shape { SPHERE, BOX }
    private enum class Mat { LAMBERTIAN, METAL, DIELECTRIC, DIFFUSE_LIGHT }

    /** One object the user has placed in the scene. */
    private data class SceneObject(
        val shape: Shape,
        val mat: Mat,
        val color: Color,
        val fuzz: Double,
        val ior: Double,
        val position: Vec3,
        val radius: Double,
        val size: Double
    )

    /** Always uses a period as decimal separator, always shows leading zero. */
    private fun Double.format(decimals: Int = 2): String =
        String.format(Locale.ROOT, "%." + decimals + "f", this)

    // ---------- UI controls ----------
    private lateinit var frame: JFrame
    private lateinit var widthField: JTextField
    private lateinit var heightField: JTextField
    private lateinit var samplesField: JTextField
    private lateinit var depthField: JTextField
    private lateinit var outputField: JTextField

    private lateinit var shapeBox: JComboBox<String>
    private lateinit var matBox: JComboBox<String>
    private lateinit var posX: JTextField
    private lateinit var posY: JTextField
    private lateinit var posZ: JTextField
    private lateinit var sizeField: JTextField
    private lateinit var fuzzField: JTextField
    private lateinit var iorField: JTextField
    private lateinit var colorPreview: JPanel
    private lateinit var selectedColor: Color

    // Camera controls
    private lateinit var vfovField: JTextField
    private lateinit var camFromX: JTextField
    private lateinit var camFromY: JTextField
    private lateinit var camFromZ: JTextField
    private lateinit var camAtX: JTextField
    private lateinit var camAtY: JTextField
    private lateinit var camAtZ: JTextField
    private lateinit var defocusField: JTextField
    private lateinit var focusDistField: JTextField
    private lateinit var camColorPreview: JPanel
    private lateinit var camSelectedColor: Color

    private lateinit var sceneList: JList<SceneObject>
    private lateinit var sceneModel: DefaultListModel<SceneObject>
    private lateinit var renderBtn: JButton
    private lateinit var statusLabel: JLabel

    private lateinit var predefinedBox: JComboBox<String>
    private lateinit var saveBtn: JButton
    private lateinit var loadBtn: JButton

    // Image display (prominent, resizes with window)
    private lateinit var imageLabel: JLabel

    /** Currently active predefined scene (if any). When set, rendering uses Scenes.kt directly. */
    private var currentSpec: SceneSpec? = null

    @JvmStatic
    fun main(args: Array<String>) {
        SwingUtilities.invokeLater { buildUI() }
    }

    private fun buildUI() {
        frame = JFrame("RayTracer Scene Builder")
        frame.defaultCloseOperation = WindowConstants.EXIT_ON_CLOSE
        frame.layout = BorderLayout(10, 10)

        selectedColor = Color(0.73, 0.73, 0.73)
        camSelectedColor = Color(0.7, 0.8, 1.0)

        frame.add(buildSizePanel(), BorderLayout.NORTH)
        frame.add(buildSceneEditor(), BorderLayout.WEST)
        frame.add(buildRightPanel(), BorderLayout.CENTER)
        frame.add(buildBottom(), BorderLayout.SOUTH)

        frame.pack()
        frame.setLocationRelativeTo(null)
        frame.setMinimumSize(Dimension(1000, 700))
        frame.isVisible = true
    }

    /** Create a titled card panel with padding. */
    private fun card(title: String, content: JComponent): JPanel {
        val panel = JPanel(BorderLayout())
        panel.border = CompoundBorder(
            TitledBorder(
                BorderFactory.createLineBorder(AWTColor(0xCC, 0xCC, 0xCC), 1),
                title,
                TitledBorder.LEFT,
                TitledBorder.TOP,
                Font(Font.SANS_SERIF, Font.BOLD, 13),
                AWTColor(0x66, 0x66, 0x66)
            ),
            BorderFactory.createEmptyBorder(12, 12, 12, 12)
        )
        panel.add(content, BorderLayout.CENTER)
        return panel
    }

    private fun styledButton(text: String, accent: Boolean = true): JButton {
        val b = JButton(text)
        b.font = Font(Font.SANS_SERIF, Font.PLAIN, 13)
        b.preferredSize = if (accent) Dimension(160, 36) else Dimension(120, 32)
        b.setCursor(Cursor(Cursor.HAND_CURSOR))
        b.addMouseListener(object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) {
                if (accent) b.background = AWTColor(0x3B, 0x82, 0xF0)
                else b.background = AWTColor(0xE2, 0xE8, 0xF0)
            }
            override fun mouseExited(e: MouseEvent) {
                if (accent) b.background = AWTColor(0x4A, 0x90, 0xE2)
                else b.background = AWTColor(0xF0, 0xF4, 0xF8)
            }
        })
        if (accent) {
            b.background = AWTColor(0x4A, 0x90, 0xE2)
            b.foreground = AWTColor.WHITE
        } else {
            b.background = AWTColor(0xF0, 0xF4, 0xF8)
            b.foreground = AWTColor(0x33, 0x33, 0x33)
        }
        return b
    }

    private fun textField(text: String, cols: Int): JTextField {
        val f = JTextField(text, cols)
        f.font = Font(Font.SANS_SERIF, Font.PLAIN, 13)
        return f
    }

    private fun label(text: String, muted: Boolean = false): JLabel {
        val l = JLabel(text)
        l.font = Font(Font.SANS_SERIF, Font.PLAIN, 13)
        l.foreground = if (muted) AWTColor(0x66, 0x66, 0x66) else AWTColor(0x33, 0x33, 0x33)
        return l
    }

    /** TOP: image size presets + custom width/height, samples, max depth, output. */
    private fun buildSizePanel(): JPanel {
        val panel = JPanel(FlowLayout(FlowLayout.LEFT, 12, 8))
        panel.border = BorderFactory.createEmptyBorder(8, 12, 8, 12)

        val preset = JPanel(FlowLayout(FlowLayout.LEFT, 8, 0))
        preset.add(label("Size:"))
        val sizes = listOf(
            Pair("400×225", 400 to 225),
            Pair("800×450", 800 to 450),
            Pair("1200×675", 1200 to 675),
            Pair("1920×1080", 1920 to 1080)
        )
        for ((label, wh) in sizes) {
            val (w, h) = wh
            val b = JButton(label)
            b.font = Font(Font.SANS_SERIF, Font.PLAIN, 12)
            b.preferredSize = Dimension(76, 26)
            b.addActionListener { setSize(w, h) }
            preset.add(b)
        }
        panel.add(preset)

        panel.add(Box.createHorizontalStrut(16))
        panel.add(label("Custom:"))
        widthField = textField(DEFAULT_WIDTH.toString(), 6)
        heightField = textField(DEFAULT_HEIGHT.toString(), 6)
        panel.add(label("W:"))
        panel.add(widthField)
        panel.add(label("H:"))
        panel.add(heightField)

        panel.add(Box.createHorizontalStrut(16))
        panel.add(label("Samples:"))
        samplesField = textField(DEFAULT_SAMPLES.toString(), 6)
        panel.add(samplesField)
        panel.add(label("Max depth:"))
        depthField = textField(DEFAULT_MAX_DEPTH.toString(), 6)
        panel.add(depthField)

        panel.add(Box.createHorizontalStrut(16))
        panel.add(label("Output:"))
        outputField = textField("render.ppm", 14)
        panel.add(outputField)

        return panel
    }

    private fun setSize(w: Int, h: Int) {
        widthField.text = w.toString()
        heightField.text = h.toString()
    }

    /** LEFT: add-object form (top) + scene object list (bottom). */
    private fun buildSceneEditor(): JComponent {
        val panel = JPanel(BorderLayout(0, 10))
        panel.border = BorderFactory.createEmptyBorder(0, 12, 0, 8)
        panel.add(buildAddPanel(), BorderLayout.NORTH)
        panel.add(buildScenePanel(), BorderLayout.CENTER)
        return panel
    }

    /** Form to create and add one object to the scene. */
    private fun buildAddPanel(): JPanel {
        val inner = JPanel(GridBagLayout())
        val c = GridBagConstraints()
        c.anchor = GridBagConstraints.WEST
        c.insets = Insets(6, 8, 6, 8)
        c.fill = GridBagConstraints.HORIZONTAL
        c.weightx = 1.0

        var row = 0

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        inner.add(label("<html><b>Shape:</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        shapeBox = JComboBox(arrayOf("Sphere", "Box"))
        inner.add(shapeBox, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        inner.add(label("<html><b>Material:</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        matBox = JComboBox(arrayOf("Lambertian (matte)", "Metal", "Dielectric (glass)", "Diffuse light"))
        inner.add(matBox, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        inner.add(label("<html><b>Color:</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 1
        val colorRow = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        val swatches = listOf(
            Pair("White", Color(0.73, 0.73, 0.73)),
            Pair("Red", Color(0.65, 0.05, 0.05)),
            Pair("Green", Color(0.12, 0.45, 0.15)),
            Pair("Blue", Color(0.2, 0.2, 1.0)),
            Pair("Yellow", Color(1.0, 0.8, 0.2)),
            Pair("Gray", Color(0.5, 0.5, 0.5))
        )
        for ((name, col) in swatches) {
            val b = JButton(name)
            b.font = Font(Font.SANS_SERIF, Font.PLAIN, 11)
            b.preferredSize = Dimension(48, 20)
            b.background = awtColor(col)
            b.border = BorderFactory.createLineBorder(AWTColor.GRAY, 1)
            b.addActionListener { setColor(col) }
            colorRow.add(b)
        }
        val pickBtn = styledButton("Pick…", false)
        pickBtn.preferredSize = Dimension(60, 22)
        pickBtn.addActionListener {
            val c2 = JColorChooser.showDialog(frame, "Choose color", awtColor(selectedColor))
            if (c2 != null) setColor(Color(c2.red / 255.0, c2.green / 255.0, c2.blue / 255.0))
        }
        colorRow.add(pickBtn)
        colorPreview = JPanel()
        colorPreview.preferredSize = Dimension(22, 18)
        colorPreview.border = BorderFactory.createLineBorder(AWTColor.GRAY, 1)
        updateColorPreview()
        colorRow.add(colorPreview)
        inner.add(colorRow, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        inner.add(label("<html><b>Position (x, y, z):</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        val posRow = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        posX = textField("0.0", 7)
        posY = textField("0.0", 7)
        posZ = textField("0.0", 7)
        posRow.add(label("x:")); posRow.add(posX)
        posRow.add(label("y:")); posRow.add(posY)
        posRow.add(label("z:")); posRow.add(posZ)
        inner.add(posRow, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        inner.add(label("<html><b>Radius / Size:</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        sizeField = textField("1.0", 7)
        inner.add(sizeField, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        inner.add(label("Metal fuzz (0–1):"), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        fuzzField = textField("0.0", 7)
        inner.add(fuzzField, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        inner.add(label("Dielectric IOR (e.g. 1.5):"), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        iorField = textField("1.5", 7)
        inner.add(iorField, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 2
        c.fill = GridBagConstraints.NONE
        c.anchor = GridBagConstraints.CENTER
        val addBtn = styledButton("Add to scene")
        addBtn.addActionListener { addObject() }
        inner.add(addBtn, c)

        return card("Add object", inner)
    }

    private fun setColor(col: Color) {
        selectedColor = col
        updateColorPreview()
    }

    private fun updateColorPreview() {
        colorPreview.background = awtColor(selectedColor)
    }

    private fun awtColor(c: Color): java.awt.Color =
        java.awt.Color((c.x * 255).toInt().coerceIn(0, 255),
            (c.y * 255).toInt().coerceIn(0, 255),
            (c.z * 255).toInt().coerceIn(0, 255))

    private fun parseDouble(field: JTextField, fallback: Double): Double {
        return try { field.text.toDouble() } catch (_: NumberFormatException) { fallback }
    }

    private fun addObject() {
        val shape = when (shapeBox.selectedItem) { "Sphere" -> Shape.SPHERE; else -> Shape.BOX }
        val mat = when (matBox.selectedItem) {
            "Metal" -> Mat.METAL
            "Dielectric (glass)" -> Mat.DIELECTRIC
            "Diffuse light" -> Mat.DIFFUSE_LIGHT
            else -> Mat.LAMBERTIAN
        }
        val obj = SceneObject(
            shape = shape,
            mat = mat,
            color = selectedColor,
            fuzz = parseDouble(fuzzField, 0.0),
            ior = parseDouble(iorField, 1.5),
            position = Vec3(
                parseDouble(posX, 0.0),
                parseDouble(posY, 0.0),
                parseDouble(posZ, 0.0)
            ),
            radius = parseDouble(sizeField, 1.0),
            size = parseDouble(sizeField, 1.0)
        )
        sceneModel.addElement(obj)
        sceneList.ensureIndexIsVisible(sceneModel.size - 1)
        currentSpec = null
        statusLabel.text = "Added ${obj.shape} to scene"
    }

    /** Scene object list with visual rendering (color dot + shape icon + clean text). */
    private fun buildScenePanel(): JPanel {
        val panel = JPanel(BorderLayout(0, 6))

        sceneModel = DefaultListModel()
        sceneList = JList(sceneModel)
        sceneList.visibleRowCount = 16
        sceneList.fixedCellHeight = 30
        sceneList.cellRenderer = SceneObjectCellRenderer()
        sceneList.selectionBackground = AWTColor(0xE3, 0xEC, 0xF8)
        sceneList.selectionForeground = AWTColor(0x33, 0x33, 0x33)
        val scroll = JScrollPane(sceneList)
        scroll.border = BorderFactory.createLineBorder(AWTColor(0xCC, 0xCC, 0xCC), 1)
        panel.add(scroll, BorderLayout.CENTER)

        val bottom = JPanel(FlowLayout(FlowLayout.LEFT, 8, 8))
        val removeBtn = styledButton("Remove selected", false)
        removeBtn.preferredSize = Dimension(130, 30)
        removeBtn.addActionListener {
            val idx = sceneList.selectedIndex
            if (idx >= 0) {
                sceneModel.remove(idx)
                currentSpec = null
            }
        }
        val clearBtn = styledButton("Clear scene", false)
        clearBtn.preferredSize = Dimension(110, 30)
        clearBtn.addActionListener {
            sceneModel.clear()
            currentSpec = null
        }
        bottom.add(removeBtn)
        bottom.add(clearBtn)
        panel.add(bottom, BorderLayout.SOUTH)

        return card("Objects in scene", panel)
    }

    /** Custom list cell renderer: color dot, shape icon, clean text. */
    private class SceneObjectCellRenderer : DefaultListCellRenderer() {
        override fun getListCellRendererComponent(
            list: JList<*>, value: Any?, index: Int, isSelected: Boolean, cellHasFocus: Boolean
        ): Component {
            val obj = value as? SceneObject ?: return super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus)

            val shapeIcon = when (obj.shape) {
                Shape.SPHERE -> "\u25CF " // ●
                Shape.BOX -> "\u25A0 "    // ■
            }
            val matShort = when (obj.mat) {
                Mat.LAMBERTIAN -> "Matte"
                Mat.METAL -> "Metal"
                Mat.DIELECTRIC -> "Glass"
                Mat.DIFFUSE_LIGHT -> "Emissive"
            }
            val detail = when (obj.shape) {
                Shape.SPHERE -> "r=${obj.radius.format(2)}"
                Shape.BOX -> "size=${obj.size.format(2)}"
            }
            val pos = "(${obj.position.x.format(1)},${obj.position.y.format(1)},${obj.position.z.format(1)})"
            val text = "$shapeIcon$matShort  $detail  @ $pos"

            val comp = super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus) as JComponent
            comp.background = if (isSelected) {
                AWTColor(0xE3, 0xEC, 0xF8)
            } else {
                val base = awtColor(obj.color)
                AWTColor(
                    ((base.red * 0.15 + 245).toInt()).coerceIn(0, 255),
                    ((base.green * 0.15 + 245).toInt()).coerceIn(0, 255),
                    ((base.blue * 0.15 + 245).toInt()).coerceIn(0, 255)
                )
            }
            comp.isOpaque = true
            comp.font = Font(Font.SANS_SERIF, Font.PLAIN, 13)
            comp.foreground = AWTColor(0x33, 0x33, 0x33)
            (comp as JLabel).icon = ColoredDot(awtColor(obj.color))
            (comp as JLabel).horizontalTextPosition = SwingConstants.LEFT
            (comp as JLabel).iconTextGap = 8
            return comp
        }
    }

    /** Tiny colored dot used as the list icon. */
    private class ColoredDot(val color: java.awt.Color) : Icon {
        override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.setColor(color)
            g2.fillOval(x + 2, y + 2, 10, 10)
            g2.setColor(AWTColor(0, 0, 0, 60))
            g2.drawOval(x + 2, y + 2, 10, 10)
        }
        override fun getIconWidth(): Int = 16
        override fun getIconHeight(): Int = 16
    }

    /** RIGHT: camera settings (top) + rendered image (bottom, prominent). */
    private fun buildRightPanel(): JComponent {
        val panel = JPanel(BorderLayout(0, 10))
        panel.border = BorderFactory.createEmptyBorder(0, 8, 0, 12)
        panel.add(buildCameraPanel(), BorderLayout.NORTH)
        panel.add(buildImageViewer(), BorderLayout.CENTER)
        return panel
    }

    /** Camera settings panel: vfov, lookFrom, lookAt, defocus, focusDist, background. */
    private fun buildCameraPanel(): JPanel {
        val inner = JPanel(GridBagLayout())
        val c = GridBagConstraints()
        c.anchor = GridBagConstraints.WEST
        c.insets = Insets(6, 8, 6, 8)
        c.fill = GridBagConstraints.HORIZONTAL
        c.weightx = 1.0

        var row = 0

        c.gridx = 0; c.gridy = row; c.gridwidth = 4
        inner.add(label("<html><b>View:</b></html>", true), c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 1
        inner.add(label("vfov (deg):"), c)
        c.gridx = 1; c.gridy = row; c.gridwidth = 1
        vfovField = textField("20.0", 7)
        inner.add(vfovField, c)
        c.gridx = 2; c.gridy = row; c.gridwidth = 1
        inner.add(label("defocus angle:"), c)
        c.gridx = 3; c.gridy = row; c.gridwidth = 1
        defocusField = textField("0.6", 7)
        inner.add(defocusField, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 1
        inner.add(label("focus dist:"), c)
        c.gridx = 1; c.gridy = row; c.gridwidth = 1
        focusDistField = textField("10.0", 7)
        inner.add(focusDistField, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 4
        inner.add(label("<html><b>lookFrom (x, y, z):</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 4
        val fromRow = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        camFromX = textField("13.0", 7)
        camFromY = textField("2.0", 7)
        camFromZ = textField("3.0", 7)
        fromRow.add(label("x:")); fromRow.add(camFromX)
        fromRow.add(label("y:")); fromRow.add(camFromY)
        fromRow.add(label("z:")); fromRow.add(camFromZ)
        inner.add(fromRow, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 4
        inner.add(label("<html><b>lookAt (x, y, z):</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 4
        val atRow = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        camAtX = textField("0.0", 7)
        camAtY = textField("0.0", 7)
        camAtZ = textField("0.0", 7)
        atRow.add(label("x:")); atRow.add(camAtX)
        atRow.add(label("y:")); atRow.add(camAtY)
        atRow.add(label("z:")); atRow.add(camAtZ)
        inner.add(atRow, c)
        row++

        c.gridx = 0; c.gridy = row; c.gridwidth = 4
        inner.add(label("<html><b>Background:</b></html>", true), c)
        row++
        c.gridx = 0; c.gridy = row; c.gridwidth = 1
        val bgRow = JPanel(FlowLayout(FlowLayout.LEFT, 8, 2))
        val swatches = listOf(
            Pair("Sky", Color(0.7, 0.8, 1.0)),
            Pair("Black", Color(0.0, 0.0, 0.0)),
            Pair("White", Color(1.0, 1.0, 1.0)),
            Pair("Gray", Color(0.5, 0.5, 0.5))
        )
        for ((name, col) in swatches) {
            val b = JButton(name)
            b.font = Font(Font.SANS_SERIF, Font.PLAIN, 11)
            b.preferredSize = Dimension(48, 20)
            b.background = awtColor(col)
            b.border = BorderFactory.createLineBorder(AWTColor.GRAY, 1)
            b.addActionListener { setCamColor(col) }
            bgRow.add(b)
        }
        val pickBtn = styledButton("Pick…", false)
        pickBtn.preferredSize = Dimension(60, 22)
        pickBtn.addActionListener {
            val c2 = JColorChooser.showDialog(frame, "Choose background", awtColor(camSelectedColor))
            if (c2 != null) setCamColor(Color(c2.red / 255.0, c2.green / 255.0, c2.blue / 255.0))
        }
        bgRow.add(pickBtn)
        camColorPreview = JPanel()
        camColorPreview.preferredSize = Dimension(22, 18)
        camColorPreview.border = BorderFactory.createLineBorder(AWTColor.GRAY, 1)
        updateCamColorPreview()
        bgRow.add(camColorPreview)
        inner.add(bgRow, c)

        return card("Camera settings", inner)
    }

    private fun setCamColor(col: Color) {
        camSelectedColor = col
        updateCamColorPreview()
    }

    private fun updateCamColorPreview() {
        camColorPreview.background = awtColor(camSelectedColor)
    }

    /** Image viewer: shows the rendered PPM after rendering completes. Expands with window. */
    private fun buildImageViewer(): JComponent {
        val panel = JPanel(BorderLayout())

        imageLabel = JLabel("Rendered image will appear here", SwingConstants.CENTER)
        imageLabel.horizontalAlignment = SwingConstants.CENTER
        imageLabel.verticalAlignment = SwingConstants.CENTER
        imageLabel.font = Font(Font.SANS_SERIF, Font.ITALIC, 15)
        imageLabel.foreground = AWTColor(0x99, 0x99, 0x99)

        val scroll = JScrollPane(imageLabel)
        scroll.border = BorderFactory.createLineBorder(AWTColor(0xCC, 0xCC, 0xCC), 1)
        panel.add(scroll, BorderLayout.CENTER)
        return card("Rendered image", panel)
    }

    /** BOTTOM: predefined scene dropdown, save/load, render button, status. */
    private fun buildBottom(): JPanel {
        val panel = JPanel(BorderLayout(10, 8))
        panel.border = BorderFactory.createEmptyBorder(10, 12, 12, 12)

        // Left: predefined scene dropdown + save/load
        val left = JPanel(FlowLayout(FlowLayout.LEFT, 10, 0))
        left.add(label("Predefined:"))
        predefinedBox = JComboBox(predefinedScenes.map { it.name }.toTypedArray())
        predefinedBox.preferredSize = Dimension(170, 30)
        predefinedBox.addActionListener { loadPredefined() }
        left.add(predefinedBox)
        left.add(label("  |  ", muted = true))

        saveBtn = styledButton("Save scene…", false)
        saveBtn.preferredSize = Dimension(120, 30)
        saveBtn.addActionListener { saveScene() }
        left.add(saveBtn)

        loadBtn = styledButton("Load scene…", false)
        loadBtn.preferredSize = Dimension(120, 30)
        loadBtn.addActionListener { loadScene() }
        left.add(loadBtn)

        // Center: render button
        val center = JPanel(FlowLayout(FlowLayout.CENTER, 0, 0))
        renderBtn = styledButton("Render scene")
        renderBtn.preferredSize = Dimension(160, 36)
        renderBtn.addActionListener { render() }
        center.add(renderBtn)

        statusLabel = label("Ready", muted = true)

        panel.add(left, BorderLayout.WEST)
        panel.add(center, BorderLayout.CENTER)
        panel.add(statusLabel, BorderLayout.SOUTH)

        return panel
    }

    /** Apply a predefined scene's camera, size, and objects to the UI. */
    private fun loadPredefined() {
        val name = predefinedBox.selectedItem as String
        val spec = findSpecByName(name) ?: return

        // Apply camera settings
        vfovField.text = spec.camera.vfov.format(1)
        defocusField.text = spec.camera.defocusAngle.format(1)
        focusDistField.text = spec.camera.focusDist.format(1)
        camFromX.text = spec.camera.lookFrom.x.format(1)
        camFromY.text = spec.camera.lookFrom.y.format(1)
        camFromZ.text = spec.camera.lookFrom.z.format(1)
        camAtX.text = spec.camera.lookAt.x.format(1)
        camAtY.text = spec.camera.lookAt.y.format(1)
        camAtZ.text = spec.camera.lookAt.z.format(1)
        setCamColor(spec.camera.background)

        // Apply image size & render settings
        widthField.text = spec.camera.imageWidth.toString()
        heightField.text = spec.camera.imageHeight.toString()
        samplesField.text = spec.camera.samplesPerPixel.toString()
        depthField.text = spec.camera.maxDepth.toString()
        outputField.text = spec.outputName

        // Load objects into the scene list
        sceneModel.clear()
        addSceneObjects(spec.name)
        currentSpec = spec
        predefinedBox.setSelectedItem("None")
        statusLabel.text = "Predefined scene '$name' loaded — camera & objects set"
    }

    /** Add SceneObjects matching the named predefined scene (for list display). */
    private fun addSceneObjects(name: String) {
        when (name) {
            "Cornell box" -> cornellBoxObjects()
            "Cornell box smoke" -> cornellBoxObjects()
            "Bouncing balls" -> bouncingBallsObjects()
            "Checkered spheres" -> checkeredSpheresObjects()
            "Perlin spheres" -> perlinSpheresObjects()
            "Quads" -> quadsObjects()
            "Simple light" -> simpleLightObjects()
        }
    }

    // ---- Predefined SceneObject lists (for GUI list display only) ----

    private fun cornellBoxObjects() {
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.73, 0.73, 0.73), 0.0, 1.5, Vec3(265.0, 165.0, 295.0), 0.0, 165.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.73, 0.73, 0.73), 0.0, 1.5, Vec3(130.0, 82.5, 65.0), 0.0, 165.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.65, 0.05, 0.05), 0.0, 1.5, Vec3(0.0, 277.5, 0.0), 0.0, 555.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.12, 0.45, 0.15), 0.0, 1.5, Vec3(555.0, 277.5, 0.0), 0.0, 555.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.73, 0.73, 0.73), 0.0, 1.5, Vec3(277.5, 0.0, 277.5), 0.0, 555.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.73, 0.73, 0.73), 0.0, 1.5, Vec3(277.5, 555.0, 277.5), 0.0, 555.0)
        add(Shape.BOX, Mat.DIFFUSE_LIGHT, Color(15.0, 15.0, 15.0), 0.0, 1.5, Vec3(343.0, 554.0, 332.0), 0.0, 105.0)
    }

    private fun bouncingBallsObjects() {
        add(Shape.SPHERE, Mat.LAMBERTIAN, Color(0.55, 0.65, 0.45), 0.0, 1.5, Vec3(0.0, -1000.0, 0.0), 1000.0, 0.0)
        add(Shape.SPHERE, Mat.DIELECTRIC, Color(1.0, 1.0, 1.0), 0.0, 1.5, Vec3(0.0, 1.0, 0.0), 1.0, 0.0)
        add(Shape.SPHERE, Mat.LAMBERTIAN, Color(0.4, 0.2, 0.1), 0.0, 1.5, Vec3(-4.0, 1.0, 0.0), 1.0, 0.0)
        add(Shape.SPHERE, Mat.METAL, Color(0.7, 0.6, 0.5), 0.0, 1.5, Vec3(4.0, 1.0, 0.0), 1.0, 0.0)
    }

    private fun checkeredSpheresObjects() {
        add(Shape.SPHERE, Mat.LAMBERTIAN, Color(0.55, 0.65, 0.45), 0.0, 1.5, Vec3(0.0, -10.0, 0.0), 10.0, 0.0)
        add(Shape.SPHERE, Mat.LAMBERTIAN, Color(0.55, 0.65, 0.45), 0.0, 1.5, Vec3(0.0, 10.0, 0.0), 10.0, 0.0)
    }

    private fun perlinSpheresObjects() {
        add(Shape.SPHERE, Mat.LAMBERTIAN, Color(0.55, 0.65, 0.45), 0.0, 1.5, Vec3(0.0, -1000.0, 0.0), 1000.0, 0.0)
        add(Shape.SPHERE, Mat.LAMBERTIAN, Color(0.55, 0.65, 0.45), 0.0, 1.5, Vec3(0.0, 2.0, 0.0), 2.0, 0.0)
    }

    private fun quadsObjects() {
        add(Shape.BOX, Mat.LAMBERTIAN, Color(1.0, 0.2, 0.2), 0.0, 1.5, Vec3(-3.0, 0.0, 3.0), 0.0, 4.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.2, 1.0, 0.2), 0.0, 1.5, Vec3(0.0, 0.0, 2.0), 0.0, 4.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.2, 0.2, 1.0), 0.0, 1.5, Vec3(3.0, 0.0, 3.0), 0.0, 4.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(1.0, 0.5, 0.0), 0.0, 1.5, Vec3(0.0, 5.0, 3.0), 0.0, 4.0)
        add(Shape.BOX, Mat.LAMBERTIAN, Color(0.2, 0.8, 0.8), 0.0, 1.5, Vec3(0.0, -1.5, 3.0), 0.0, 4.0)
    }

    private fun simpleLightObjects() {
        add(Shape.SPHERE, Mat.LAMBERTIAN, Color(0.55, 0.65, 0.45), 0.0, 1.5, Vec3(0.0, -1000.0, 0.0), 1000.0, 0.0)
        add(Shape.SPHERE, Mat.DIFFUSE_LIGHT, Color(4.0, 4.0, 4.0), 0.0, 1.5, Vec3(0.0, 7.0, 0.0), 2.0, 0.0)
    }

    private fun add(
        shape: Shape,
        mat: Mat,
        color: Color,
        fuzz: Double,
        ior: Double,
        position: Vec3,
        radius: Double,
        size: Double
    ) {
        sceneModel.addElement(SceneObject(shape, mat, color, fuzz, ior, position, radius, size))
    }

    private fun render() {
        val w = try { widthField.text.toInt() } catch (_: NumberFormatException) { DEFAULT_WIDTH }
        val h = try { heightField.text.toInt() } catch (_: NumberFormatException) { DEFAULT_HEIGHT }
        val samples = try { samplesField.text.toInt() } catch (_: NumberFormatException) { DEFAULT_SAMPLES }
        val depth = try { depthField.text.toInt() } catch (_: NumberFormatException) { DEFAULT_MAX_DEPTH }
        val outPath = outputField.text.takeIf { it.isNotEmpty() } ?: "render.ppm"

        renderBtn.isEnabled = false
        renderBtn.text = "Rendering…"
        statusLabel.text = "Rendering $w×$h ($samples spp, depth $depth)…"

        val worker = object : SwingWorker<Void, Void>() {
            override fun doInBackground(): Void? {
                val cam = Camera(
                    aspectRatio = w.toDouble() / h,
                    imageWidth = w,
                    samplesPerPixel = samples,
                    maxDepth = depth,
                    vfov = parseDouble(vfovField, 20.0),
                    lookFrom = Vec3(
                        parseDouble(camFromX, 13.0),
                        parseDouble(camFromY, 2.0),
                        parseDouble(camFromZ, 3.0)
                    ),
                    lookAt = Vec3(
                        parseDouble(camAtX, 0.0),
                        parseDouble(camAtY, 0.0),
                        parseDouble(camAtZ, 0.0)
                    ),
                    vup = Vec3(0.0, 1.0, 0.0),
                    defocusAngle = parseDouble(defocusField, 0.6),
                    focusDist = parseDouble(focusDistField, 10.0),
                    background = camSelectedColor
                )

                val world: HittableList = if (currentSpec != null) {
                    val hittable = currentSpec!!.buildWorld()
                    HittableList(hittable)
                } else {
                    buildWorld((0 until sceneModel.size).map { sceneModel.getElementAt(it) })
                }

                cam.render(world, File(outPath))
                return null
            }

            override fun done() {
                renderBtn.isEnabled = true
                renderBtn.text = "Render scene"
                statusLabel.text = "Render complete → $outPath"
                showImage(outPath)
                JOptionPane.showMessageDialog(frame,
                    "Render finished!\nSaved to: $outPath\n(${w}×$h, $samples spp, depth $depth)",
                    "Render complete",
                    JOptionPane.INFORMATION_MESSAGE)
            }
        }
        worker.execute()
    }

    /** Parse a P3 PPM file and display it in the image viewer. */
    private fun showImage(path: String) {
        SwingUtilities.invokeLater {
            try {
                val img = loadPpmImage(path)
                if (img != null) {
                    val scaled = scaleImageToFit(img)
                    imageLabel.icon = ImageIcon(scaled)
                    imageLabel.text = null
                    statusLabel.text = "Render complete → $path  (image displayed on the right)"
                    frame.pack()
                } else {
                    imageLabel.text = "Could not load image: $path"
                    imageLabel.icon = null
                }
            } catch (e: Exception) {
                imageLabel.text = "Error displaying image: ${e.message}"
                imageLabel.icon = null
                e.printStackTrace()
            }
        }
    }

    /** Scale the image to fit within the current image viewer size while preserving aspect ratio. */
    private fun scaleImageToFit(img: BufferedImage): BufferedImage {
        val panelW = imageLabel.parent?.size?.width ?: 640
        val panelH = imageLabel.parent?.size?.height ?: 360
        val maxW = (panelW - 40).coerceAtLeast(200)
        val maxH = (panelH - 60).coerceAtLeast(150)

        val scale = (maxW / img.width.toDouble()).coerceAtMost(maxH / img.height.toDouble()).coerceAtMost(1.0)
        val newW = (img.width * scale).toInt().coerceAtLeast(1)
        val newH = (img.height * scale).toInt().coerceAtLeast(1)
        if (newW == img.width && newH == img.height) return img
        val scaled = BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB)
        val g2 = scaled.createGraphics()
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g2.drawImage(img, 0, 0, newW, newH, null)
        g2.dispose()
        return scaled
    }

    /** Parse a P3 (ASCII) PPM file into a BufferedImage. */
    private fun loadPpmImage(path: String): BufferedImage? {
        val content = Files.readString(Paths.get(path), StandardCharsets.US_ASCII)
        val tokens = content.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        var idx = 0

        if (idx >= tokens.size || tokens[idx] != "P3") return null
        idx++

        while (idx < tokens.size && tokens[idx].startsWith("#")) idx++

        val w = tokens[idx++].toInt()
        val h = tokens[idx++].toInt()
        val maxval = tokens[idx++].toDouble()

        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (idx + 2 >= tokens.size) break
                val r = ((tokens[idx++].toDouble() / maxval) * 255).toInt().coerceIn(0, 255)
                val g = ((tokens[idx++].toDouble() / maxval) * 255).toInt().coerceIn(0, 255)
                val b = ((tokens[idx++].toDouble() / maxval) * 255).toInt().coerceIn(0, 255)
                img.setRGB(x, y, (0xFF shl 24) or (r shl 16) or (g shl 8) or b)
            }
        }
        return img
    }

    /** Convert the user's placed objects into a HittableList for the renderer. */
    private fun buildWorld(objects: List<SceneObject>): HittableList {
        val world = HittableList()
        for (obj in objects) {
            val mat: material.Material = when (obj.mat) {
                Mat.LAMBERTIAN -> Lambertian(obj.color)
                Mat.METAL -> Metal(obj.color, obj.fuzz.coerceIn(0.0, 1.0))
                Mat.DIELECTRIC -> Dielectric(obj.ior.coerceAtLeast(0.0))
                Mat.DIFFUSE_LIGHT -> DiffuseLight(obj.color)
            }
            when (obj.shape) {
                Shape.SPHERE -> world.add(Sphere(obj.position, obj.radius.coerceAtLeast(0.0), mat))
                Shape.BOX -> {
                    val half = Vec3(obj.size / 2, obj.size / 2, obj.size / 2)
                    world.add(box(obj.position - half, obj.position + half, mat))
                }
            }
        }
        return world
    }

    // ---------- Save / load / predefined scenes ----------

    private fun saveScene() {
        val chooser = JFileChooser()
        chooser.dialogTitle = "Save scene"
        chooser.selectedFile = File("scene.txt")
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return
        val file = chooser.selectedFile
        try {
            val lines = mutableListOf<String>()
            lines.add("# RayTracer scene file")
            lines.add("# CAMERA,vfov,lookFrom.x,lookFrom.y,lookFrom.z,lookAt.x,lookAt.y,lookAt.z,defocusAngle,focusDist,bg.r,bg.g,bg.b")
            lines.add(cameraToLine())
            lines.add("# shape,material,r,g,b,fuzz,ior,x,y,z,radius,size")
            for (i in 0 until sceneModel.size) {
                val obj = sceneModel.getElementAt(i)
                lines.add(sceneToLine(obj))
            }
            Files.writeString(
                Paths.get(file.absolutePath),
                lines.joinToString("\n") + "\n",
                StandardCharsets.UTF_8
            )
            statusLabel.text = "Scene saved to ${file.name}"
        } catch (e: Exception) {
            statusLabel.text = "Save failed: ${e.message}"
            e.printStackTrace()
        }
    }

    private fun loadScene() {
        val chooser = JFileChooser()
        chooser.dialogTitle = "Load scene"
        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return
        val file = chooser.selectedFile
        try {
            val lines = Files.readAllLines(Paths.get(file.absolutePath), StandardCharsets.UTF_8)
            val objects = mutableListOf<SceneObject>()
            var cameraLoaded = false
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
                when {
                    trimmed.startsWith("CAMERA,") -> {
                        applyCameraLine(trimmed)
                        cameraLoaded = true
                    }
                    else -> {
                        val obj = lineToScene(trimmed)
                        if (obj != null) objects.add(obj)
                    }
                }
            }
            sceneModel.clear()
            for (obj in objects) sceneModel.addElement(obj)
            currentSpec = null
            predefinedBox.setSelectedItem("None")
            val camMsg = if (cameraLoaded) " with camera settings" else ""
            statusLabel.text = "Loaded ${objects.size} objects$camMsg from ${file.name}"
        } catch (e: Exception) {
            statusLabel.text = "Load failed: ${e.message}"
            e.printStackTrace()
        }
    }

    private fun cameraToLine(): String {
        return "CAMERA,${vfovField.text},${camFromX.text},${camFromY.text},${camFromZ.text}," +
            "${camAtX.text},${camAtY.text},${camAtZ.text},${defocusField.text},${focusDistField.text}," +
            "${camSelectedColor.x},${camSelectedColor.y},${camSelectedColor.z}"
    }

    private fun applyCameraLine(line: String) {
        try {
            val parts = line.split(",")
            if (parts.size != 13 || parts[0] != "CAMERA") return
            vfovField.text = parts[1]
            camFromX.text = parts[2]
            camFromY.text = parts[3]
            camFromZ.text = parts[4]
            camAtX.text = parts[5]
            camAtY.text = parts[6]
            camAtZ.text = parts[7]
            defocusField.text = parts[8]
            focusDistField.text = parts[9]
            setCamColor(Color(parts[10].toDouble(), parts[11].toDouble(), parts[12].toDouble()))
        } catch (_: Exception) {
            // ignore malformed camera line
        }
    }

    private fun sceneToLine(obj: SceneObject): String {
        val c = obj.color
        return "${obj.shape},${obj.mat},${c.x},${c.y},${c.z},${obj.fuzz},${obj.ior}," +
            "${obj.position.x},${obj.position.y},${obj.position.z},${obj.radius},${obj.size}"
    }

    private fun lineToScene(line: String): SceneObject? {
        try {
            val parts = line.split(",")
            if (parts.size != 12) return null
            val shape = when (parts[0]) { "SPHERE" -> Shape.SPHERE; "BOX" -> Shape.BOX; else -> return null }
            val mat = when (parts[1]) {
                "LAMBERTIAN" -> Mat.LAMBERTIAN
                "METAL" -> Mat.METAL
                "DIELECTRIC" -> Mat.DIELECTRIC
                "DIFFUSE_LIGHT" -> Mat.DIFFUSE_LIGHT
                else -> return null
            }
            return SceneObject(
                shape = shape,
                mat = mat,
                color = Color(parts[2].toDouble(), parts[3].toDouble(), parts[4].toDouble()),
                fuzz = parts[5].toDouble(),
                ior = parts[6].toDouble(),
                position = Vec3(parts[7].toDouble(), parts[8].toDouble(), parts[9].toDouble()),
                radius = parts[10].toDouble(),
                size = parts[11].toDouble()
            )
        } catch (_: Exception) {
            return null
        }
    }
}
