package app.plainwright.design.model

import app.plainwright.design.R

/** What templates are for, as people look for them. */
enum class Purpose(val title: Int) {
    POSTS(R.string.posts), STORIES(R.string.stories), POSTERS(R.string.posters), INVITATIONS(R.string.invitations),
    WORK(R.string.work), CERTIFICATES(R.string.certificates), LOGOS(R.string.logos),
}

/** A page to start from. Everything on it is an ordinary item, so all of it can be changed. */
class Template(val id: String, val title: Int, val purpose: Purpose, val format: Format, val background: Int, private val fill: Page.() -> Unit) {
    /** Its design. [fit] gives letters the height they need; what stands on a spot from the top moves down with it. */
    fun design(id: String, name: String, fit: (Item) -> Item): Design =
        Design(id, name, format, background, Page(format.width.toFloat(), format.height.toFloat(), fit).apply(fill).items)
}

/** Puts things on a page. Places and widths are shares of the page's width, heights and tops of its height, and letters of its width. */
class Page(private val w: Float, private val h: Float, private val fit: (Item) -> Item) {
    val items = mutableListOf<Item>()

    fun text(
        text: String, top: Float, size: Float, colour: Long, x: Float = 0.5f, width: Float = 0.84f, face: Face = Face.SANS, bold: Boolean = false, italic: Boolean = false,
        side: Side = Side.MIDDLE,
    ) {
        val item = fit(Item(items.size + 1, Kind.TEXT, x * w, 0f, width * w, 1f, colour = colour.toInt(), text = text, size = size * w, face = face, bold = bold, italic = italic, side = side))
        items += item.copy(y = top * h + item.height / 2)
    }

    /** [height] is a share of the page's width too when [square] is on, so circles stay round. */
    fun shape(figure: Figure, x: Float, y: Float, width: Float, height: Float, colour: Long, angle: Float = 0f, square: Boolean = false) {
        items += Item(items.size + 1, Kind.SHAPE, x * w, y * h, width * w, height * if (square) w else h, angle, colour.toInt(), figure = figure)
    }

    fun photo(x: Float, y: Float, width: Float, height: Float, figure: Figure = Figure.RECTANGLE, square: Boolean = false) {
        items += Item(items.size + 1, Kind.PHOTO, x * w, y * h, width * w, height * if (square) w else h, figure = figure)
    }
}

private const val WHITE = 0xFFFFFFFF
private const val CREAM = 0xFFF2EEE6
private const val INK = 0xFF15130F
private const val VIOLET = 0xFF7C3AED
private const val NAVY = 0xFF1E3A8A
private const val ORANGE = 0xFFEA580C
private const val AMBER = 0xFFF59E0B
private const val TEAL = 0xFF0D9488
private const val FOREST = 0xFF166534
private const val RED = 0xFFDC2626
private const val PINK = 0xFFFBCFE8
private const val PLUM = 0xFF831843
private const val SKY = 0xFFBAE6FD
private const val SAND = 0xFFE7DCC8
private const val BROWN = 0xFF92603A

val TEMPLATES: List<Template> = listOf(
    Template("news", R.string.t_news, Purpose.POSTS, Format.SQUARE, CREAM.toInt()) {
        shape(Figure.OVAL, 0.86f, 0.14f, 0.62f, 0.62f, VIOLET, square = true)
        shape(Figure.OVAL, 0.1f, 0.96f, 0.34f, 0.34f, AMBER, square = true)
        text("Big news", 0.4f, 0.15f, INK, x = 0.47f, bold = true, side = Side.LEFT)
        text("Say in one line what is new.", 0.62f, 0.05f, INK, x = 0.47f, side = Side.LEFT)
    },
    Template("quote", R.string.t_quote, Purpose.POSTS, Format.SQUARE, NAVY.toInt()) {
        text("“", 0.08f, 0.32f, AMBER, face = Face.SERIF, bold = true)
        text("Write the words you want people to remember.", 0.33f, 0.078f, WHITE, face = Face.SERIF, italic = true)
        shape(Figure.LINE, 0.5f, 0.77f, 0.14f, 0.006f, AMBER)
        text("Who said it", 0.81f, 0.042f, WHITE)
    },
    Template("sale", R.string.t_sale, Purpose.POSTS, Format.SQUARE, RED.toInt()) {
        shape(Figure.STAR, 0.5f, 0.42f, 1.15f, 1.15f, 0xFFB91C1C, angle = 12f, square = true)
        text("SALE", 0.24f, 0.3f, WHITE, width = 0.96f, face = Face.NARROW, bold = true)
        shape(Figure.ROUNDED, 0.5f, 0.7f, 0.62f, 0.12f, WHITE)
        text("This week only", 0.665f, 0.055f, RED, bold = true)
        text("Your shop, your street", 0.84f, 0.042f, WHITE)
    },
    Template("photo-post", R.string.t_photo_post, Purpose.POSTS, Format.PORTRAIT, WHITE.toInt()) {
        photo(0.5f, 0.36f, 0.88f, 0.6f, Figure.RECTANGLE)
        text("A title for your photo", 0.71f, 0.082f, INK, width = 0.88f, bold = true, side = Side.LEFT)
        text("And a line or two about where it was and why it matters.", 0.86f, 0.042f, 0xFF57534E, width = 0.88f, side = Side.LEFT)
    },
    Template("story-photo", R.string.t_story_photo, Purpose.STORIES, Format.STORY, INK.toInt()) {
        photo(0.5f, 0.5f, 1f, 1f)
        shape(Figure.RECTANGLE, 0.5f, 0.82f, 1f, 0.36f, VIOLET)
        text("What is happening", 0.68f, 0.11f, WHITE, bold = true, side = Side.LEFT)
        text("When and where, in a few words.", 0.83f, 0.052f, WHITE, side = Side.LEFT)
    },
    Template("story-thanks", R.string.t_thanks, Purpose.STORIES, Format.STORY, PINK.toInt()) {
        shape(Figure.OVAL, 0.5f, 0.42f, 0.82f, 0.82f, WHITE, square = true)
        text("Thank you", 0.35f, 0.14f, PLUM, face = Face.SCRIPT, bold = true)
        text("for being here", 0.455f, 0.055f, PLUM)
        shape(Figure.STAR, 0.18f, 0.14f, 0.14f, 0.14f, WHITE, angle = 15f, square = true)
        shape(Figure.STAR, 0.84f, 0.74f, 0.2f, 0.2f, WHITE, angle = -12f, square = true)
        text("Your name", 0.88f, 0.05f, PLUM)
    },
    Template("wallpaper", R.string.t_wallpaper, Purpose.STORIES, Format.WALLPAPER, SKY.toInt()) {
        shape(Figure.OVAL, 0.5f, 0.6f, 0.46f, 0.46f, AMBER, square = true)
        shape(Figure.TRIANGLE, 0.22f, 0.86f, 1.1f, 0.4f, TEAL)
        shape(Figure.TRIANGLE, 0.85f, 0.9f, 1.2f, 0.34f, 0xFF115E59)
        text("One step at a time", 0.3f, 0.07f, 0xFF115E59, bold = true)
    },
    Template("event", R.string.t_event, Purpose.POSTERS, Format.A4, AMBER.toInt()) {
        shape(Figure.OVAL, 0.8f, 0.2f, 0.72f, 0.72f, ORANGE, square = true)
        shape(Figure.RECTANGLE, 0.5f, 0.9f, 1f, 0.2f, INK)
        text("Name of\nthe event", 0.36f, 0.145f, INK, bold = true, side = Side.LEFT)
        text("Say what people can expect: music, food, a talk, a game.", 0.61f, 0.043f, INK, side = Side.LEFT)
        text("Saturday, 6 pm", 0.835f, 0.062f, WHITE, bold = true, side = Side.LEFT)
        text("Place, street, town", 0.9f, 0.04f, WHITE, side = Side.LEFT)
    },
    Template("missing", R.string.t_missing, Purpose.POSTERS, Format.A4, WHITE.toInt()) {
        shape(Figure.RECTANGLE, 0.5f, 0.08f, 1f, 0.16f, RED)
        text("MISSING", 0.022f, 0.175f, WHITE, width = 0.96f, bold = true)
        photo(0.5f, 0.42f, 0.8f, 0.46f)
        text("Name, and what it looks like", 0.675f, 0.052f, INK, bold = true)
        text("Last seen on Monday near the park. Shy, please don't chase.", 0.755f, 0.037f, INK)
        shape(Figure.ROUNDED, 0.5f, 0.92f, 0.86f, 0.09f, INK)
        text("Call 000 000 000", 0.894f, 0.058f, WHITE, bold = true)
    },
    Template("hiring", R.string.t_hiring, Purpose.POSTERS, Format.A4, TEAL.toInt()) {
        shape(Figure.ROUNDED, 0.5f, 0.6f, 0.86f, 0.64f, WHITE)
        text("We are hiring", 0.09f, 0.118f, WHITE, bold = true)
        text("The job", 0.33f, 0.078f, TEAL, width = 0.72f, bold = true, side = Side.LEFT)
        text("• What you will do\n• When and how often\n• What it pays", 0.42f, 0.043f, INK, width = 0.72f, side = Side.LEFT)
        text("You", 0.59f, 0.078f, TEAL, width = 0.72f, bold = true, side = Side.LEFT)
        text("• What you can do already\n• What you would like to learn", 0.68f, 0.043f, INK, width = 0.72f, side = Side.LEFT)
        text("Come by or write to us", 0.83f, 0.045f, INK, width = 0.72f, bold = true, side = Side.LEFT)
    },
    Template("menu", R.string.t_menu, Purpose.POSTERS, Format.FLYER, FOREST.toInt()) {
        shape(Figure.RECTANGLE, 0.5f, 0.5f, 0.88f, 0.914f, CREAM)
        text("Menu", 0.08f, 0.16f, FOREST, face = Face.SERIF, bold = true, italic = true)
        shape(Figure.LINE, 0.5f, 0.225f, 0.2f, 0.003f, FOREST)
        text("Starters", 0.26f, 0.055f, FOREST, face = Face.SERIF, bold = true)
        text("Soup of the day\nBread and olives", 0.315f, 0.042f, INK, face = Face.SERIF)
        text("Mains", 0.44f, 0.055f, FOREST, face = Face.SERIF, bold = true)
        text("Fish with lemon\nLentil stew\nPasta with tomatoes", 0.495f, 0.042f, INK, face = Face.SERIF)
        text("Sweet", 0.665f, 0.055f, FOREST, face = Face.SERIF, bold = true)
        text("Apple cake\nIce cream", 0.72f, 0.042f, INK, face = Face.SERIF)
        text("Open every day from noon", 0.88f, 0.034f, FOREST, face = Face.SERIF, italic = true)
    },
    Template("for-sale", R.string.t_for_sale, Purpose.POSTERS, Format.FLYER, WHITE.toInt()) {
        photo(0.5f, 0.27f, 1f, 0.54f)
        shape(Figure.ROUNDED, 0.27f, 0.54f, 0.42f, 0.075f, ORANGE)
        text("For sale", 0.518f, 0.066f, WHITE, x = 0.27f, width = 0.42f, bold = true)
        text("What it is", 0.61f, 0.098f, INK, bold = true, side = Side.LEFT)
        text("How old it is, how well it works, and why you no longer need it.", 0.71f, 0.042f, INK, side = Side.LEFT)
        text("Price", 0.85f, 0.09f, ORANGE, bold = true, side = Side.LEFT)
        text("000 000 000", 0.865f, 0.055f, INK, side = Side.RIGHT)
    },
    Template("birthday", R.string.t_birthday, Purpose.INVITATIONS, Format.CARD, VIOLET.toInt()) {
        shape(Figure.OVAL, 0.05f, 0.1f, 0.3f, 0.3f, AMBER, square = true)
        shape(Figure.OVAL, 0.95f, 0.95f, 0.42f, 0.42f, 0xFFDB2777, square = true)
        shape(Figure.STAR, 0.88f, 0.17f, 0.12f, 0.12f, AMBER, angle = 18f, square = true)
        shape(Figure.STAR, 0.1f, 0.84f, 0.09f, 0.09f, PINK, angle = -10f, square = true)
        text("You're invited!", 0.2f, 0.095f, WHITE, bold = true)
        text("Name is turning 10", 0.44f, 0.056f, WHITE)
        text("Sunday at 3 pm, at our place", 0.57f, 0.042f, WHITE)
        text("Tell us by Friday if you can come", 0.76f, 0.032f, PINK)
    },
    Template("wedding", R.string.t_wedding, Purpose.INVITATIONS, Format.CARD, CREAM.toInt()) {
        shape(Figure.RECTANGLE, 0.5f, 0.5f, 0.92f, 0.886f, BROWN)
        shape(Figure.RECTANGLE, 0.5f, 0.5f, 0.91f, 0.872f, CREAM)
        text("Together with their families", 0.17f, 0.03f, BROWN, face = Face.SERIF, italic = true)
        text("Name & Name", 0.28f, 0.1f, INK, face = Face.SCRIPT, bold = true)
        text("invite you to their wedding", 0.52f, 0.036f, INK, face = Face.SERIF)
        shape(Figure.LINE, 0.5f, 0.635f, 0.12f, 0.004f, BROWN)
        text("Saturday, 12 June, at 2 pm", 0.68f, 0.036f, INK, face = Face.SERIF, bold = true)
        text("Place and address", 0.76f, 0.03f, INK, face = Face.SERIF)
    },
    Template("business-plain", R.string.t_business, Purpose.WORK, Format.BUSINESS, WHITE.toInt()) {
        shape(Figure.RECTANGLE, 0.02f, 0.5f, 0.04f, 1f, VIOLET)
        text("Your Name", 0.16f, 0.09f, INK, x = 0.5f, width = 0.8f, bold = true, side = Side.LEFT)
        text("What you do", 0.35f, 0.042f, VIOLET, x = 0.5f, width = 0.8f, side = Side.LEFT)
        text("000 000 000\nyou@example.com\nStreet, town", 0.6f, 0.036f, INK, x = 0.5f, width = 0.8f, side = Side.LEFT)
    },
    Template("business-photo", R.string.t_business_photo, Purpose.WORK, Format.BUSINESS, NAVY.toInt()) {
        photo(0.23f, 0.5f, 0.32f, 0.32f, Figure.OVAL, square = true)
        text("Your Name", 0.24f, 0.075f, WHITE, x = 0.7f, width = 0.52f, bold = true, side = Side.LEFT)
        text("What you do", 0.4f, 0.04f, AMBER, x = 0.7f, width = 0.52f, side = Side.LEFT)
        text("000 000 000\nyou@example.com", 0.6f, 0.036f, WHITE, x = 0.7f, width = 0.52f, side = Side.LEFT)
    },
    Template("slide-title", R.string.t_slide, Purpose.WORK, Format.SLIDE, INK.toInt()) {
        shape(Figure.OVAL, 0.92f, 0.2f, 0.36f, 0.36f, ORANGE, square = true)
        text("Title of\nyour talk", 0.27f, 0.1f, WHITE, x = 0.44f, width = 0.74f, bold = true, side = Side.LEFT)
        text("Your name, and the day", 0.74f, 0.028f, SAND, x = 0.44f, width = 0.74f, side = Side.LEFT)
    },
    Template("slide-photo", R.string.t_slide_photo, Purpose.WORK, Format.SLIDE, WHITE.toInt()) {
        photo(0.76f, 0.5f, 0.48f, 1f)
        text("One idea", 0.18f, 0.062f, INK, x = 0.265f, width = 0.41f, bold = true, side = Side.LEFT)
        text("• A first point\n• A second one\n• And what follows from them", 0.4f, 0.027f, INK, x = 0.265f, width = 0.41f, side = Side.LEFT)
    },
    Template("certificate", R.string.t_certificate, Purpose.CERTIFICATES, Format.A4_WIDE, WHITE.toInt()) {
        shape(Figure.RECTANGLE, 0.5f, 0.5f, 0.95f, 0.93f, NAVY)
        shape(Figure.RECTANGLE, 0.5f, 0.5f, 0.935f, 0.909f, WHITE)
        text("Certificate", 0.12f, 0.092f, NAVY, face = Face.SERIF, bold = true)
        text("This is to say that", 0.32f, 0.024f, INK, face = Face.SERIF, italic = true)
        text("Full Name", 0.38f, 0.082f, INK, face = Face.SCRIPT, bold = true)
        shape(Figure.LINE, 0.5f, 0.545f, 0.5f, 0.0025f, NAVY)
        text("took part in the course and finished it with success.", 0.58f, 0.026f, INK, face = Face.SERIF)
        shape(Figure.LINE, 0.25f, 0.82f, 0.26f, 0.002f, INK)
        text("Date", 0.835f, 0.02f, INK, x = 0.25f, width = 0.26f, face = Face.SERIF)
        shape(Figure.LINE, 0.75f, 0.82f, 0.26f, 0.002f, INK)
        text("Signature", 0.835f, 0.02f, INK, x = 0.75f, width = 0.26f, face = Face.SERIF)
        shape(Figure.STAR, 0.5f, 0.8f, 0.09f, 0.09f, AMBER, square = true)
    },
    Template("award", R.string.t_award, Purpose.CERTIFICATES, Format.A4_WIDE, AMBER.toInt()) {
        shape(Figure.STAR, 0.5f, 0.52f, 0.92f, 0.92f, 0xFFFBBF24, square = true)
        text("Well done!", 0.14f, 0.1f, INK, bold = true)
        text("Name", 0.42f, 0.13f, PLUM, bold = true)
        text("for reading twenty books this summer", 0.68f, 0.034f, INK)
        text("Date and signature", 0.86f, 0.022f, INK)
    },
    Template("logo-round", R.string.t_logo_round, Purpose.LOGOS, Format.LOGO, 0) {
        shape(Figure.OVAL, 0.5f, 0.5f, 0.92f, 0.92f, INK)
        shape(Figure.OVAL, 0.5f, 0.5f, 0.84f, 0.84f, CREAM)
        shape(Figure.OVAL, 0.5f, 0.5f, 0.81f, 0.81f, INK)
        text("N", 0.18f, 0.42f, CREAM, face = Face.SERIF, bold = true)
        text("NAME", 0.7f, 0.075f, CREAM, bold = true)
    },
    Template("logo-word", R.string.t_logo_word, Purpose.LOGOS, Format.LOGO, 0) {
        shape(Figure.ROUNDED, 0.36f, 0.33f, 0.28f, 0.28f, VIOLET)
        shape(Figure.OVAL, 0.6f, 0.33f, 0.28f, 0.28f, ORANGE)
        text("yourname", 0.54f, 0.17f, INK, width = 0.96f, bold = true)
    },
)
