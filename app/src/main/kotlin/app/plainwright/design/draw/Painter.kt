package app.plainwright.design.draw

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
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
import app.plainwright.design.model.Design
import app.plainwright.design.model.Face
import app.plainwright.design.model.Figure
import app.plainwright.design.model.Item
import app.plainwright.design.model.Kind
import app.plainwright.design.model.Side
import app.plainwright.design.model.filling
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Draws a design. The screen, the small pictures on the home screen, the finished picture and the PDF all come from here, so they look the same. */
object Painter {
    /** Draws in page units; whoever calls sizes the canvas. [photo] hands over a photo by its file name, or null while there is none. */
    fun draw(canvas: Canvas, design: Design, photo: (String) -> Bitmap?) {
        if (Color.alpha(design.background) != 0) {
            canvas.drawRect(0f, 0f, design.width.toFloat(), design.height.toFloat(), Paint().apply { color = design.background })
        }
        design.items.forEach { draw(canvas, it, photo) }
    }

    fun draw(canvas: Canvas, item: Item, photo: (String) -> Bitmap?) {
        canvas.save()
        canvas.translate(item.x, item.y)
        canvas.rotate(item.angle)
        val box = RectF(-item.width / 2, -item.height / 2, item.width / 2, item.height / 2)
        when (item.kind) {
            Kind.SHAPE -> canvas.drawPath(path(item.figure, box), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.colour })
            Kind.TEXT -> {
                canvas.translate(box.left, box.top)
                layout(item).draw(canvas)
            }
            Kind.PHOTO -> {
                val picture = if (item.photo.isEmpty()) null else photo(item.photo)
                if (picture == null) empty(canvas, item.figure, box) else photo(canvas, picture, item.figure, box)
            }
        }
        canvas.restore()
    }

    private fun photo(canvas: Canvas, picture: Bitmap, figure: Figure, box: RectF) {
        val (left, top, right, bottom) = filling(picture.width, picture.height, box.width() / box.height())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (figure == Figure.RECTANGLE || figure == Figure.LINE) return canvas.drawBitmap(picture, Rect(left, top, right, bottom), box, paint)
        // Painted with the photo, rather than cut out of it, so that round edges come out smooth.
        paint.shader = BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setRectToRect(RectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat()), box, Matrix.ScaleToFit.FILL) })
        }
        canvas.drawPath(path(figure, box), paint)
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
    fun fitted(item: Item): Item = if (item.kind == Kind.TEXT) item.copy(height = layout(item).height.toFloat()) else item

    /** A new line of text, no wider than its words or than [most]. */
    fun snug(item: Item, most: Float): Item {
        val paint = paint(item)
        val widest = item.text.split('\n').maxOf { paint.measureText(it) } + item.size * 0.3f
        return fitted(item.copy(width = min(widest, most)))
    }

    private fun layout(item: Item): StaticLayout =
        StaticLayout.Builder.obtain(item.text, 0, item.text.length, paint(item), item.width.roundToInt().coerceAtLeast(1))
            .setAlignment(
                when (item.side) {
                    Side.LEFT -> Layout.Alignment.ALIGN_NORMAL
                    Side.MIDDLE -> Layout.Alignment.ALIGN_CENTER
                    Side.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                },
            )
            .setIncludePad(false).setLineSpacing(0f, 1.05f).build()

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
