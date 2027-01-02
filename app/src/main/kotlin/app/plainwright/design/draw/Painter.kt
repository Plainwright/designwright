package app.plainwright.design.draw

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import app.plainwright.design.model.Bend
import app.plainwright.design.model.Design
import app.plainwright.design.model.Face
import app.plainwright.design.model.Figure
import app.plainwright.design.model.Item
import app.plainwright.design.model.Kind
import app.plainwright.design.model.Side
import app.plainwright.design.model.filling
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Draws a design. The screen, the small pictures on the home screen, the finished picture and the PDF all come from here, so they look the same. */
object Painter {
    /** Draws in page units; whoever calls sizes the canvas. [photo] hands over a photo by its file name, or null while there is none. */
    fun draw(canvas: Canvas, design: Design, photo: (String) -> Bitmap?) {
        if (Color.alpha(design.background) != 0) {
            val page = RectF(0f, 0f, design.width.toFloat(), design.height.toFloat())
            canvas.drawRect(page, Paint(Paint.DITHER_FLAG).apply { color = design.background; shader = blend(design.background, design.second, design.turn, page) })
        }
        design.items.forEach { draw(canvas, it, photo) }
    }

    fun draw(canvas: Canvas, item: Item, photo: (String) -> Bitmap?) {
        canvas.save()
        canvas.translate(item.x, item.y)
        canvas.rotate(item.angle)
        val box = RectF(-item.width / 2, -item.height / 2, item.width / 2, item.height / 2)
        // Drawn whole and then made see-through, so that a line around it doesn't show through what it is around.
        if (item.solid < 1f) canvas.saveLayerAlpha(null, (item.solid * 255).roundToInt().coerceIn(0, 255))
        when (item.kind) {
            Kind.SHAPE -> shape(canvas, path(item.figure, box), item, filled(item, box))
            Kind.DRAWING -> lines(canvas, item, box)
            Kind.TEXT -> if (item.bend != 0f) bent(canvas, item, box) else straight(canvas, item, box)
            Kind.PHOTO -> {
                val picture = if (item.photo.isEmpty()) null else photo(item.photo)
                if (picture == null) empty(canvas, item.figure, box) else photo(canvas, picture, item, box)
            }
        }
        if (item.solid < 1f) canvas.restore()
        canvas.restore()
    }

    /** The colour of [item], or its two colours going over into each other across [box]. */
    private fun filled(item: Item, box: RectF, into: Paint = Paint(Paint.ANTI_ALIAS_FLAG)): Paint = into.apply {
        color = item.colour
        shader = blend(item.colour, item.second, item.turn, box)
    }

    private fun blend(first: Int, second: Int, turn: Int, box: RectF): Shader? {
        if (second == 0) return null
        val a = turn * PI / 180
        val x = sin(a).toFloat()
        val y = cos(a).toFloat()
        val half = (abs(x) * box.width() + abs(y) * box.height()) / 2
        return LinearGradient(box.centerX() - x * half, box.centerY() - y * half, box.centerX() + x * half, box.centerY() + y * half, first, second, Shader.TileMode.CLAMP)
    }

    /** How big "all of it" is for shadows and lines around something. */
    private fun measure(item: Item) = if (item.kind == Kind.TEXT) item.size else min(item.width, item.height)

    private fun shaded(paint: Paint, item: Item) {
        if (item.shadow <= 0f) return
        val r = measure(item) * (if (item.kind == Kind.TEXT) 0.22f else 0.1f) * item.shadow
        paint.setShadowLayer(max(r, 0.5f), 0f, r * 0.6f, 0x99000000.toInt())
    }

    private fun edge(item: Item): Paint? = if (item.outline <= 0f) null else Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        strokeWidth = measure(item) * (if (item.kind == Kind.TEXT) 0.25f else 0.12f) * item.outline
        color = item.edge
    }

    private fun shape(canvas: Canvas, path: Path, item: Item, paint: Paint) {
        shaded(paint, item)
        canvas.drawPath(path, paint)
        edge(item)?.let { canvas.drawPath(path, it) }
    }

    private fun lines(canvas: Canvas, item: Item, box: RectF) {
        fun each(more: Float, paint: Paint) {
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            item.strokes.forEach { s ->
                paint.strokeWidth = s.thick * item.width + more
                canvas.drawPath(line(s.points) { x, y -> box.left + x * item.width to box.top + y * item.height }, paint)
            }
        }
        val thickest = item.strokes.maxOfOrNull { it.thick } ?: return
        val under = item.outline * thickest * item.width
        if (item.shadow > 0f || under > 0f) each(under, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (under > 0f) item.edge else item.colour
            if (item.shadow > 0f) (thickest * item.width * item.shadow).let { setShadowLayer(max(it, 0.5f), 0f, it * 0.6f, 0x99000000.toInt()) }
        })
        each(0f, filled(item, box))
    }

    /** A soft line through [points], x and y by turns; [to] says where each of them is. */
    fun line(points: List<Float>, to: (Float, Float) -> Pair<Float, Float>): Path = Path().apply {
        val at = (0 until points.size - 1 step 2).map { to(points[it], points[it + 1]) }
        if (at.isEmpty()) return@apply
        moveTo(at[0].first, at[0].second)
        // A dot is a line that hardly goes anywhere.
        if (at.size == 1) lineTo(at[0].first + 0.05f, at[0].second)
        for (i in 1 until at.size) {
            val (x0, y0) = at[i - 1]
            val (x1, y1) = at[i]
            if (i == at.lastIndex) lineTo(x1, y1) else quadTo(x0, y0, (x0 + x1) / 2, (y0 + y1) / 2)
        }
    }

    private fun behind(canvas: Canvas, item: Item, box: RectF) {
        if (item.behind == 0) return
        val r = item.size * 0.22f
        canvas.drawRoundRect(RectF(box.left - r, box.top - r * 0.6f, box.right + r, box.bottom + r * 0.6f), r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.behind })
    }

    private fun straight(canvas: Canvas, item: Item, box: RectF) {
        behind(canvas, item, box)
        canvas.translate(box.left, box.top)
        val own = RectF(0f, 0f, item.width, item.height)
        edge(item)?.let { edge ->
            val under = paint(item).apply { style = Paint.Style.STROKE; strokeJoin = edge.strokeJoin; strokeWidth = edge.strokeWidth; color = edge.color }
            shaded(under, item)
            layout(item, under).draw(canvas)
        }
        layout(item, paint(item).also { filled(item, own, it); if (item.outline <= 0f) shaded(it, item) }).draw(canvas)
    }

    /** All on one line, however many there were. */
    private fun oneLine(item: Item) = item.text.replace('\n', ' ')

    private fun bend(item: Item): Bend = paint(item).let { p -> Bend.of(p.measureText(oneLine(item)).coerceAtLeast(1f), -p.ascent() * 0.9f, p.descent() * 0.8f, item.bend) }

    private fun bent(canvas: Canvas, item: Item, box: RectF) {
        behind(canvas, item, box)
        val bend = bend(item)
        val circle = RectF(-bend.radius, bend.middle - bend.radius, bend.radius, bend.middle + bend.radius)
        // A little longer than the letters, or rounding could leave the last one out.
        val sweep = min(bend.sweep * 1.02f, 359.9f)
        val path = Path().apply { if (item.bend > 0) addArc(circle, -90 - sweep / 2, sweep) else addArc(circle, 90 + sweep / 2, -sweep) }
        val text = oneLine(item)
        fun write(paint: Paint) { paint.textAlign = Paint.Align.CENTER; canvas.drawTextOnPath(text, path, 0f, 0f, paint) }
        edge(item)?.let { edge -> write(paint(item).apply { style = Paint.Style.STROKE; strokeJoin = edge.strokeJoin; strokeWidth = edge.strokeWidth; color = edge.color; shaded(this, item) }) }
        write(paint(item).also { filled(item, box, it); if (item.outline <= 0f) shaded(it, item) })
    }

    private fun photo(canvas: Canvas, picture: Bitmap, item: Item, box: RectF) {
        val look = item.look
        val (left, top, right, bottom) = filling(picture.width, picture.height, box.width() / box.height(), look.zoom, if (look.flip) -look.across else look.across, look.down)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = look.matrix()?.let { ColorMatrixColorFilter(it) }
        val path = path(item.figure, box)
        // A see-through picture, such as a logo, has no shadow: it would be one of its box.
        if (item.shadow > 0f && !picture.hasAlpha()) canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; shaded(this, item) })
        // Painted with the photo, rather than cut out of it, so that round edges come out smooth.
        paint.shader = BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setRectToRect(RectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat()), box, Matrix.ScaleToFit.FILL)
                if (look.flip) postScale(-1f, 1f)
            })
        }
        canvas.drawPath(path, paint)
        edge(item)?.let { canvas.drawPath(path, it) }
    }

    /** Where a photo goes in a template: grey, with hills and a sun. */
    private fun empty(canvas: Canvas, figure: Figure, box: RectF) {
        canvas.drawPath(path(figure, box), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD6D1C6.toInt() })
        val s = min(box.width(), box.height()) * 0.16f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF9A9487.toInt() }
        val hills = Path().apply { moveTo(-s, s * 0.7f); lineTo(-s * 0.3f, -s * 0.3f); lineTo(s * 0.15f, s * 0.3f); lineTo(s * 0.4f, 0f); lineTo(s, s * 0.7f); close() }
        canvas.drawPath(hills, paint)
        canvas.drawCircle(s * 0.5f, -s * 0.5f, s * 0.2f, paint)
    }

    /** [item] with the height its letters need at its width. Everything else has the height it was given. */
    fun fitted(item: Item): Item = when {
        item.kind != Kind.TEXT -> item
        item.bend != 0f -> bend(item).let { item.copy(width = it.width, height = it.height) }
        else -> item.copy(height = layout(item, paint(item)).height.toFloat())
    }

    /** A new line of text, no wider than its words or than [most]. */
    fun snug(item: Item, most: Float): Item {
        val paint = paint(item)
        val widest = item.text.split('\n').maxOf { paint.measureText(it) } + item.size * 0.3f
        return fitted(item.copy(width = min(widest, most)))
    }

    private fun layout(item: Item, paint: TextPaint): StaticLayout =
        StaticLayout.Builder.obtain(item.text, 0, item.text.length, paint, item.width.roundToInt().coerceAtLeast(1))
            .setAlignment(
                when (item.side) {
                    Side.LEFT -> Layout.Alignment.ALIGN_NORMAL
                    Side.MIDDLE -> Layout.Alignment.ALIGN_CENTER
                    Side.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                },
            )
            .setIncludePad(false).setLineSpacing(0f, item.leading).build()

    /** The phone's own letters. */
    fun typeface(face: Face): Typeface = Typeface.create(
        when (face) {
            Face.SANS -> "sans-serif"
            Face.SERIF -> "serif"
            Face.NARROW -> "sans-serif-condensed"
            Face.MONO -> "monospace"
            Face.CASUAL -> "casual"
            Face.SCRIPT -> "cursive"
        },
        Typeface.NORMAL,
    )

    private fun paint(item: Item) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
        color = item.colour
        textSize = item.size
        letterSpacing = item.spacing
        val style = when {
            item.bold && item.italic -> Typeface.BOLD_ITALIC
            item.bold -> Typeface.BOLD
            item.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val face = Typeface.create(typeface(item.face), style)
        val own = if (item.font.isEmpty()) null else Fonts.get(item.font)
        typeface = if (own != null) Typeface.create(own, style) else face
        // For letters that come without a bold or slanted kind of their own.
        val missing = style and typeface.style.inv()
        isFakeBoldText = missing and Typeface.BOLD != 0
        textSkewX = if (missing and Typeface.ITALIC != 0) -0.25f else 0f
    }

    private fun path(figure: Figure, box: RectF) = Path().apply {
        when (figure) {
            Figure.RECTANGLE, Figure.LINE -> addRect(box, Path.Direction.CW)
            Figure.ROUNDED -> (min(box.width(), box.height()) * 0.2f).let { addRoundRect(box, it, it, Path.Direction.CW) }
            Figure.OVAL -> addOval(box, Path.Direction.CW)
            Figure.TRIANGLE -> { moveTo(box.centerX(), box.top); lineTo(box.right, box.bottom); lineTo(box.left, box.bottom); close() }
            Figure.HEART -> {
                val w = box.width()
                val h = box.height()
                fun x(v: Float) = box.left + v * w
                fun y(v: Float) = box.top + v * h
                moveTo(x(0.5f), y(1f))
                cubicTo(x(0.42f), y(0.9f), x(0f), y(0.62f), x(0f), y(0.3f))
                cubicTo(x(0f), y(0.1f), x(0.14f), y(0f), x(0.27f), y(0f))
                cubicTo(x(0.37f), y(0f), x(0.46f), y(0.06f), x(0.5f), y(0.17f))
                cubicTo(x(0.54f), y(0.06f), x(0.63f), y(0f), x(0.73f), y(0f))
                cubicTo(x(0.86f), y(0f), x(1f), y(0.1f), x(1f), y(0.3f))
                cubicTo(x(1f), y(0.62f), x(0.58f), y(0.9f), x(0.5f), y(1f))
                close()
            }
            Figure.DIAMOND -> corners(box, 0.5f, 0f, 1f, 0.5f, 0.5f, 1f, 0f, 0.5f)
            Figure.HEXAGON -> corners(box, 0.25f, 0f, 0.75f, 0f, 1f, 0.5f, 0.75f, 1f, 0.25f, 1f, 0f, 0.5f)
            Figure.PILL -> (min(box.width(), box.height()) / 2).let { addRoundRect(box, it, it, Path.Direction.CW) }
            Figure.ARROW -> corners(box, 0f, 0.3f, 0.6f, 0.3f, 0.6f, 0f, 1f, 0.5f, 0.6f, 1f, 0.6f, 0.7f, 0f, 0.7f)
            Figure.CROSS -> corners(box, 0.33f, 0f, 0.67f, 0f, 0.67f, 0.33f, 1f, 0.33f, 1f, 0.67f, 0.67f, 0.67f, 0.67f, 1f, 0.33f, 1f, 0.33f, 0.67f, 0f, 0.67f, 0f, 0.33f, 0.33f, 0.33f)
            Figure.BUBBLE -> {
                val body = RectF(box.left, box.top, box.right, box.top + box.height() * 0.8f)
                (min(body.width(), body.height()) * 0.25f).let { addRoundRect(body, it, it, Path.Direction.CW) }
                val tail = Path().apply { corners(box, 0.2f, 0.7f, 0.45f, 0.7f, 0.18f, 1f) }
                op(tail, Path.Op.UNION)
            }
            Figure.BURST -> {
                for (i in 0 until 32) {
                    val r = if (i % 2 == 0) 0.5f else 0.42f
                    val a = i * PI / 16
                    val x = box.centerX() + (cos(a) * r).toFloat() * box.width()
                    val y = box.centerY() + (sin(a) * r).toFloat() * box.height()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            Figure.STAR -> {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 0.5f else 0.2f
                    val a = i * PI / 5 - PI / 2
                    val x = box.centerX() + (cos(a) * r).toFloat() * box.width()
                    val y = box.centerY() + (sin(a) * r).toFloat() * box.height()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        }
    }

    /** Straight lines from corner to corner, given as x and y by turns from 0 to 1. */
    private fun Path.corners(box: RectF, vararg at: Float) {
        for (i in at.indices step 2) (box.left + at[i] * box.width()).let { x -> (box.top + at[i + 1] * box.height()).let { y -> if (i == 0) moveTo(x, y) else lineTo(x, y) } }
        close()
    }

    /** A picture of the page, [scale] times as big as its units. */
    fun picture(design: Design, scale: Float, photo: (String) -> Bitmap?): Bitmap {
        val bitmap = Bitmap.createBitmap((design.width * scale).roundToInt().coerceAtLeast(1), (design.height * scale).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        draw(canvas, design, photo)
        // A page without holes needs no see-through layer, which keeps the file small.
        if (Color.alpha(design.background) == 255) bitmap.setHasAlpha(false)
        return bitmap
    }

    /** A PDF of one page at its size on paper. Letters and shapes stay sharp however large it is printed. */
    fun pdf(design: Design, to: OutputStream, photo: (String) -> Bitmap?) {
        val scale = design.points / design.width
        val document = PdfDocument()
        try {
            for (i in 0 until design.pages) {
                val page = document.startPage(PdfDocument.PageInfo.Builder(design.points.roundToInt(), (design.height * scale).roundToInt(), i + 1).create())
                page.canvas.scale(scale, scale)
                draw(page.canvas, design.page(i), photo)
                document.finishPage(page)
            }
            document.writeTo(to)
        } finally {
            document.close()
        }
    }
}
