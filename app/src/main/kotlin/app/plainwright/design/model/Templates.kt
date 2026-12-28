package app.plainwright.design.model

import app.plainwright.design.R

/** What templates are for, as people look for them. */
enum class Purpose(val title: Int) {
    POSTS(R.string.posts), STORIES(R.string.stories), POSTERS(R.string.posters), INVITATIONS(R.string.invitations),
    WORK(R.string.work), CERTIFICATES(R.string.certificates), LOGOS(R.string.logos),
}

/** A page to start from, or several: [more] has the ones after the first, each with its background. Everything on it is an ordinary item, so all of it can be changed. */
class Template(val id: String, val title: Int, val purpose: Purpose, val format: Format, val background: Int, private vararg val more: Pair<Int, Page.() -> Unit>, private val fill: Page.() -> Unit) {
    /** Its design. [fit] gives letters the height they need; what stands on a spot from the top moves down with it. */
    fun design(id: String, name: String, fit: (Item) -> Item): Design {
        fun items(fill: Page.() -> Unit) = Page(format.width.toFloat(), format.height.toFloat(), fit).apply(fill).items
        return Design(id, name, format, background, items(fill), rest = more.map { (ground, page) -> Sheet(ground, items(page)) })
    }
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
    Template("tip", R.string.t_tip, Purpose.POSTS, Format.SQUARE, 0xFFFDE68A.toInt()) {
        shape(Figure.ROUNDED, 0.5f, 0.53f, 0.84f, 0.7f, WHITE)
        shape(Figure.ROUNDED, 0.3f, 0.18f, 0.36f, 0.12f, INK)
        text("TIP NO. 1", 0.147f, 0.052f, 0xFFFDE68A, x = 0.3f, width = 0.36f, bold = true)
        text("One small thing that makes a big difference", 0.31f, 0.083f, INK, width = 0.7f, bold = true, side = Side.LEFT)
        text("Explain in two or three lines why it works.", 0.67f, 0.045f, 0xFF57534E, width = 0.7f, side = Side.LEFT)
    },
    Template("open", R.string.t_open, Purpose.POSTS, Format.SQUARE, INK.toInt()) {
        photo(0.5f, 0.31f, 1f, 0.62f)
        text("Now open", 0.66f, 0.135f, AMBER, bold = true)
        text("Every day from 8 to 6, Main Street 1", 0.86f, 0.042f, WHITE)
    },
    Template("recipe", R.string.t_recipe, Purpose.POSTS, Format.PORTRAIT, CREAM.toInt()) {
        photo(0.5f, 0.21f, 1f, 0.42f)
        text("Name of the dish", 0.455f, 0.088f, FOREST, face = Face.SERIF, bold = true, side = Side.LEFT)
        text("4 people, 30 minutes", 0.56f, 0.04f, 0xFF57534E, side = Side.LEFT)
        text("• 200 g of this\n• 2 of those\n• A little salt\n• One lemon", 0.64f, 0.045f, INK, face = Face.SERIF, x = 0.29f, width = 0.42f, side = Side.LEFT)
        text("1. Cut it all up.\n2. Cook it slowly.\n3. Eat it with friends.", 0.64f, 0.045f, INK, face = Face.SERIF, x = 0.735f, width = 0.43f, side = Side.LEFT)
    },
    Template("this-that", R.string.t_this_that, Purpose.POSTS, Format.SQUARE, TEAL.toInt()) {
        shape(Figure.RECTANGLE, 0.75f, 0.5f, 0.5f, 1f, ORANGE)
        text("This", 0.42f, 0.12f, WHITE, x = 0.215f, width = 0.36f, bold = true)
        text("That", 0.42f, 0.12f, WHITE, x = 0.785f, width = 0.36f, bold = true)
        shape(Figure.OVAL, 0.5f, 0.5f, 0.15f, 0.15f, WHITE)
        text("or", 0.462f, 0.06f, INK, x = 0.5f, width = 0.15f, bold = true)
        text("Tell us in the comments", 0.86f, 0.045f, WHITE, bold = true)
    },
    Template("days-left", R.string.t_days, Purpose.POSTS, Format.PORTRAIT, PLUM.toInt()) {
        text("Only", 0.11f, 0.08f, PINK, bold = true)
        text("3", 0.2f, 0.5f, WHITE, bold = true)
        text("days left", 0.69f, 0.12f, PINK, bold = true)
        text("What happens then, and what to do before", 0.83f, 0.045f, WHITE)
    },
    Template("story-ask", R.string.t_ask, Purpose.STORIES, Format.STORY, VIOLET.toInt()) {
        shape(Figure.OVAL, 0.9f, 0.08f, 0.7f, 0.7f, 0xFF6D28D9, square = true)
        shape(Figure.OVAL, 0.08f, 0.95f, 0.6f, 0.6f, 0xFFDB2777, square = true)
        text("Ask me\nanything", 0.24f, 0.17f, WHITE, bold = true)
        shape(Figure.ROUNDED, 0.5f, 0.57f, 0.8f, 0.16f, WHITE)
        text("Type your question here", 0.55f, 0.05f, 0xFF78716C)
    },
    Template("story-day", R.string.t_day, Purpose.STORIES, Format.STORY, CREAM.toInt()) {
        text("My day", 0.09f, 0.15f, INK, face = Face.SCRIPT, bold = true)
        photo(0.5f, 0.38f, 0.8f, 0.34f, Figure.ROUNDED)
        text("7:00  Up and out\n9:00  Work\n13:00  Lunch in the sun\n18:00  Home", 0.6f, 0.058f, INK, width = 0.76f, side = Side.LEFT)
        text("How was yours?", 0.88f, 0.05f, ORANGE, bold = true)
    },
    Template("story-new", R.string.t_new_in, Purpose.STORIES, Format.STORY, ORANGE.toInt()) {
        photo(0.5f, 0.44f, 0.76f, 0.76f, Figure.OVAL, square = true)
        text("NEW IN", 0.08f, 0.19f, WHITE, face = Face.NARROW, bold = true)
        shape(Figure.STAR, 0.82f, 0.29f, 0.3f, 0.3f, INK, angle = 14f, square = true)
        text("wow", 0.276f, 0.055f, WHITE, x = 0.82f, width = 0.2f, bold = true)
        text("What it is", 0.71f, 0.095f, WHITE, bold = true)
        text("Price, and where to find it", 0.8f, 0.05f, WHITE)
    },
    Template("concert", R.string.t_concert, Purpose.POSTERS, Format.A4, INK.toInt()) {
        shape(Figure.OVAL, 0.5f, 0.4f, 0.9f, 0.9f, 0xFFDB2777, square = true)
        shape(Figure.OVAL, 0.5f, 0.4f, 0.64f, 0.64f, VIOLET, square = true)
        shape(Figure.OVAL, 0.5f, 0.4f, 0.38f, 0.38f, AMBER, square = true)
        text("LIVE", 0.3f, 0.3f, WHITE, face = Face.NARROW, bold = true)
        text("Name of the band", 0.75f, 0.09f, WHITE, bold = true)
        text("Friday at 8 pm, the old mill", 0.845f, 0.045f, PINK)
        text("Free entry", 0.91f, 0.045f, AMBER, bold = true)
    },
    Template("course", R.string.t_course, Purpose.POSTERS, Format.A4, WHITE.toInt()) {
        photo(0.5f, 0.2f, 1f, 0.4f)
        shape(Figure.RECTANGLE, 0.5f, 0.92f, 1f, 0.16f, NAVY)
        text("Learn something new", 0.44f, 0.1f, NAVY, bold = true, side = Side.LEFT)
        text("Six evenings for beginners. Bring nothing but yourself.", 0.62f, 0.045f, INK, side = Side.LEFT)
        text("Tuesdays from 7 to 9 pm", 0.73f, 0.05f, ORANGE, bold = true, side = Side.LEFT)
        text("Sign up: 000 000 000", 0.895f, 0.055f, WHITE, bold = true)
    },
    Template("flea", R.string.t_flea, Purpose.POSTERS, Format.A4, 0xFFFDE047.toInt()) {
        shape(Figure.STAR, 0.84f, 0.12f, 0.4f, 0.4f, RED, angle = 10f, square = true)
        text("Free\nentry", 0.083f, 0.052f, WHITE, x = 0.84f, width = 0.24f, bold = true)
        text("FLEA\nMARKET", 0.26f, 0.23f, INK, width = 0.94f, face = Face.NARROW, bold = true)
        text("Old things looking for new homes", 0.66f, 0.05f, INK)
        shape(Figure.LINE, 0.5f, 0.75f, 0.84f, 0.004f, INK)
        text("Sunday, 10 to 4", 0.78f, 0.078f, INK, bold = true)
        text("On the square in front of the church", 0.87f, 0.045f, INK)
    },
    Template("rules", R.string.t_rules, Purpose.POSTERS, Format.A4, FOREST.toInt()) {
        text("In this house", 0.09f, 0.13f, CREAM, face = Face.SCRIPT, bold = true)
        text("we say please\nwe laugh a lot\nwe share the cake\nwe say sorry\nwe turn off the lights\nwe hug", 0.28f, 0.076f, CREAM, face = Face.SERIF)
        shape(Figure.LINE, 0.5f, 0.86f, 0.2f, 0.003f, AMBER)
        text("Every day", 0.885f, 0.05f, AMBER, face = Face.SERIF, italic = true)
    },
    Template("prices", R.string.t_prices, Purpose.POSTERS, Format.FLYER, WHITE.toInt()) {
        shape(Figure.RECTANGLE, 0.5f, 0.11f, 1f, 0.22f, PLUM)
        text("Your salon", 0.065f, 0.12f, WHITE, face = Face.SCRIPT, bold = true)
        text("Cut\nWash and cut\nColour\nChildren\nBeard", 0.3f, 0.056f, INK, x = 0.36f, width = 0.52f, side = Side.LEFT)
        text("00\n00\n00\n00\n00", 0.3f, 0.056f, PLUM, x = 0.8f, width = 0.24f, bold = true, side = Side.RIGHT)
        shape(Figure.LINE, 0.5f, 0.71f, 0.84f, 0.003f, PLUM)
        text("Monday to Saturday, 9 to 6", 0.75f, 0.043f, INK)
        text("000 000 000", 0.82f, 0.07f, PLUM, bold = true)
    },
    Template("baby", R.string.t_baby, Purpose.INVITATIONS, Format.CARD, SKY.toInt()) {
        shape(Figure.OVAL, 0.5f, 0.53f, 0.74f, 0.9f, WHITE)
        shape(Figure.STAR, 0.12f, 0.2f, 0.1f, 0.1f, WHITE, angle = 12f, square = true)
        shape(Figure.STAR, 0.89f, 0.78f, 0.13f, 0.13f, WHITE, angle = -14f, square = true)
        text("Hello, little one", 0.27f, 0.058f, NAVY, width = 0.6f, face = Face.SCRIPT, bold = true)
        text("Name was born", 0.44f, 0.045f, INK, width = 0.56f)
        text("on 1 May at 4:20 am, 3400 g", 0.55f, 0.03f, INK, width = 0.6f)
        text("and we are over the moon", 0.66f, 0.032f, NAVY, width = 0.56f, italic = true)
    },
    Template("dinner", R.string.t_dinner, Purpose.INVITATIONS, Format.CARD, INK.toInt()) {
        photo(0.25f, 0.5f, 0.5f, 1f)
        text("Dinner\nat ours", 0.15f, 0.085f, AMBER, x = 0.75f, width = 0.42f, face = Face.SERIF, bold = true)
        shape(Figure.LINE, 0.75f, 0.52f, 0.12f, 0.004f, AMBER)
        text("Saturday at 7 pm", 0.57f, 0.035f, WHITE, x = 0.75f, width = 0.42f)
        text("Just bring an appetite", 0.66f, 0.03f, CREAM, x = 0.75f, width = 0.42f, italic = true)
    },
    Template("graduation", R.string.t_graduation, Purpose.INVITATIONS, Format.CARD, NAVY.toInt()) {
        shape(Figure.RECTANGLE, 0.5f, 0.5f, 0.92f, 0.886f, AMBER)
        shape(Figure.RECTANGLE, 0.5f, 0.5f, 0.905f, 0.865f, NAVY)
        text("She did it!", 0.17f, 0.115f, AMBER, face = Face.SERIF, bold = true)
        text("Come and celebrate Name with us", 0.44f, 0.042f, WHITE, width = 0.8f)
        text("Friday, 20 June, from 5 pm", 0.58f, 0.038f, WHITE, bold = true, width = 0.8f)
        text("In the garden behind the house", 0.7f, 0.032f, SAND, width = 0.8f)
    },
    Template("business-dark", R.string.t_business_dark, Purpose.WORK, Format.BUSINESS, INK.toInt()) {
        shape(Figure.OVAL, 0.98f, 0.1f, 0.5f, 0.5f, TEAL, square = true)
        text("Your Name", 0.5f, 0.092f, WHITE, x = 0.5f, width = 0.84f, bold = true, side = Side.LEFT)
        text("What you do", 0.67f, 0.042f, 0xFF5EEAD4, x = 0.5f, width = 0.84f, side = Side.LEFT)
        text("000 000 000, you@example.com", 0.82f, 0.034f, SAND, x = 0.5f, width = 0.84f, side = Side.LEFT)
    },
    Template(
        "talk", R.string.t_talk, Purpose.WORK, Format.SLIDE, NAVY.toInt(),
        WHITE.toInt() to {
            shape(Figure.RECTANGLE, 0.015f, 0.5f, 0.03f, 1f, NAVY)
            text("What this is about", 0.12f, 0.055f, NAVY, x = 0.5f, width = 0.82f, bold = true, side = Side.LEFT)
            text("• Where we are today\n• What we want to change\n• How we get there", 0.36f, 0.036f, INK, x = 0.5f, width = 0.82f, side = Side.LEFT)
        },
        WHITE.toInt() to {
            photo(0.26f, 0.5f, 0.52f, 1f)
            text("One picture says it", 0.2f, 0.05f, NAVY, x = 0.76f, width = 0.42f, bold = true, side = Side.LEFT)
            text("And two or three short sentences say the rest.", 0.52f, 0.029f, INK, x = 0.76f, width = 0.42f, side = Side.LEFT)
        },
        AMBER.toInt() to {
            text("42", 0.12f, 0.26f, INK, bold = true)
            text("One number people should take home", 0.72f, 0.038f, INK, bold = true)
        },
        NAVY.toInt() to {
            text("Thank you", 0.3f, 0.11f, WHITE, bold = true)
            text("Questions? you@example.com", 0.62f, 0.032f, AMBER)
        },
    ) {
        shape(Figure.OVAL, 0.9f, 0.85f, 0.42f, 0.42f, AMBER, square = true)
        text("The name of\nyour talk", 0.24f, 0.095f, WHITE, x = 0.47f, width = 0.8f, bold = true, side = Side.LEFT)
        text("Who you are, where, and when", 0.72f, 0.03f, SAND, x = 0.42f, width = 0.7f, side = Side.LEFT)
    },
    Template(
        "carousel", R.string.t_carousel, Purpose.POSTS, Format.PORTRAIT, VIOLET.toInt(),
        CREAM.toInt() to {
            text("1", 0.08f, 0.24f, VIOLET, bold = true, side = Side.LEFT)
            text("The first thing", 0.36f, 0.1f, INK, bold = true, side = Side.LEFT)
            text("Say it in two or three lines, so that it can be read in a moment.", 0.6f, 0.05f, INK, side = Side.LEFT)
        },
        CREAM.toInt() to {
            text("2", 0.08f, 0.24f, ORANGE, bold = true, side = Side.LEFT)
            text("The second one", 0.36f, 0.1f, INK, bold = true, side = Side.LEFT)
            text("Copy this page for as many more as you need.", 0.6f, 0.05f, INK, side = Side.LEFT)
        },
        INK.toInt() to {
            text("Did it help?", 0.32f, 0.12f, WHITE, bold = true)
            text("Save it, and send it to someone who needs it.", 0.55f, 0.052f, SAND)
        },
    ) {
        text("Three things nobody told you about it", 0.24f, 0.115f, WHITE, bold = true, side = Side.LEFT)
        shape(Figure.ROUNDED, 0.26f, 0.8f, 0.36f, 0.09f, AMBER)
        text("Swipe  →", 0.778f, 0.052f, INK, x = 0.26f, width = 0.34f, bold = true)
    },
    Template("medal", R.string.t_medal, Purpose.CERTIFICATES, Format.A4, WHITE.toInt()) {
        shape(Figure.RECTANGLE, 0.5f, 0.11f, 1f, 0.22f, RED)
        shape(Figure.OVAL, 0.5f, 0.27f, 0.4f, 0.4f, AMBER, square = true)
        shape(Figure.OVAL, 0.5f, 0.27f, 0.33f, 0.33f, 0xFFFBBF24, square = true)
        text("1", 0.195f, 0.2f, WHITE, width = 0.3f, bold = true)
        text("First place", 0.46f, 0.12f, INK, bold = true)
        text("goes to", 0.57f, 0.045f, 0xFF57534E)
        text("Name", 0.61f, 0.12f, RED, bold = true)
        text("for the fastest run of the day", 0.73f, 0.045f, INK)
        text("Date and signature", 0.9f, 0.034f, 0xFF57534E)
    },
    Template("thanks-cert", R.string.t_thanks_cert, Purpose.CERTIFICATES, Format.A4_WIDE, FOREST.toInt()) {
        shape(Figure.ROUNDED, 0.5f, 0.5f, 0.92f, 0.88f, CREAM)
        text("Thank you", 0.14f, 0.1f, FOREST, face = Face.SCRIPT, bold = true)
        text("Full Name", 0.36f, 0.072f, INK, face = Face.SERIF, bold = true)
        text("You gave your time so that others had it easier. We won't forget it.", 0.54f, 0.028f, INK, width = 0.6f, face = Face.SERIF)
        text("The whole team", 0.78f, 0.028f, FOREST, face = Face.SERIF, italic = true)
    },
    Template("logo-letter", R.string.t_logo_letter, Purpose.LOGOS, Format.LOGO, 0) {
        shape(Figure.ROUNDED, 0.5f, 0.5f, 0.8f, 0.8f, TEAL)
        text("a", 0.09f, 0.62f, WHITE, bold = true)
    },
    Template("logo-badge", R.string.t_logo_badge, Purpose.LOGOS, Format.LOGO, 0) {
        shape(Figure.STAR, 0.5f, 0.24f, 0.26f, 0.26f, AMBER)
        text("YOUR NAME", 0.42f, 0.13f, INK, width = 0.96f, bold = true)
        shape(Figure.LINE, 0.5f, 0.6f, 0.6f, 0.008f, AMBER)
        text("since 2026", 0.64f, 0.07f, INK, face = Face.SERIF, italic = true)
    },
    Template("logo-leaf", R.string.t_logo_leaf, Purpose.LOGOS, Format.LOGO, 0) {
        shape(Figure.OVAL, 0.41f, 0.32f, 0.17f, 0.38f, FOREST, angle = -28f)
        shape(Figure.OVAL, 0.59f, 0.32f, 0.17f, 0.38f, 0xFF65A30D, angle = 28f)
        text("Green Shop", 0.58f, 0.14f, FOREST, width = 0.96f, face = Face.SERIF, bold = true)
    },
)
