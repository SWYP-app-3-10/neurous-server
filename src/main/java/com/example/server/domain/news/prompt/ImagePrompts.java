package com.example.server.domain.news.prompt;

public final class ImagePrompts {

    private ImagePrompts() {}

    /** Neurous 일러스트 시스템 썸네일 프롬프트. %s 순서: 제목, 본문 컨텍스트 */
    public static final String NEUROUS_THUMBNAIL = """
            Create a wide thumbnail illustration for a news article.

            Use the provided Neurous character image as the PRIMARY and HIGHEST-PRIORITY visual style reference.

            The new illustration must look as if it belongs to the EXACT SAME illustration system as the Neurous character reference.

            Do not invent a new illustration style.
            Do not reinterpret the Neurous style as generic cute illustration, cartoon, vector art, or 3D render.

            ━━━━━━━━━━━━━━━━━━
            ARTICLE MEANING
            ━━━━━━━━━━━━━━━━━━

            Read both the article title and article context carefully.

            Identify the article's main subject, event, change, problem, or relationship.

            Translate the main meaning into a simple and immediately recognizable visual.

            Use:

            - 1 main focal subject
            - 0–2 supporting elements when necessary
            - approximately 1–3 recognizable elements total

            Do not illustrate every detail of the article.
            Do not use abstract symbolism when a concrete visual representation is possible.

            ━━━━━━━━━━━━━━━━━━
            NEUROUS VISUAL STYLE
            ━━━━━━━━━━━━━━━━━━

            Match the provided Neurous character reference closely.

            The visual style must have:

            - simple, rounded, soft silhouettes
            - no visible outlines
            - vivid but soft main colors
            - very bright light areas, sometimes approaching white
            - rich and deep color shadows
            - large, smooth internal color transitions
            - bright, low-saturation backgrounds
            - soft and slightly blurred background elements
            - minimal surface details
            - cute, soft, playful, and approachable feeling

            The main subject should feel colorful and vivid, while the background should remain brighter, softer, and less saturated.

            The main subject should stand out through stronger color intensity and richer internal color variation, NOT through a dark background.

            ━━━━━━━━━━━━━━━━━━
            COLOR & GRADIENT — CRITICAL
            ━━━━━━━━━━━━━━━━━━

            Color variation inside each object is one of the most important characteristics of the Neurous style.

            Within each main object, use:

            very light / near-white tinted color
            → vivid main color
            → deeper version of the same color

            For example:

            yellow → creamy near-white yellow → vivid yellow → deep warm orange

            purple → pale lavender → vivid purple → deep violet

            blue → pale blue-white → vivid blue → deep blue

            The difference between light and dark areas should be clearly visible.

            However, ALL color transitions INSIDE an object must be extremely smooth and gradual.

            Do NOT create:

            - hard color bands
            - abrupt shading changes
            - segmented color blocks
            - flat two-tone fills
            - hard internal boundaries
            - simple flat gradients

            The gradient should softly spread across the form and create a gentle sense of depth through color.

            If there is no specific reason for a hard boundary, use a smooth gradient.

            Hard edges are allowed ONLY where two separate objects meet.
            Do NOT use hard edges to divide light, base color, and shadow within the same object.

            The bright area should feel like the object's color becoming lighter toward white, NOT like a glossy reflection.

            The dark area should feel like the object's color becoming richer and deeper, NOT like a black cast shadow.

            ━━━━━━━━━━━━━━━━━━
            NO OUTLINES — ABSOLUTE RULE
            ━━━━━━━━━━━━━━━━━━

            DO NOT use outlines.

            DO NOT use:

            - contour lines
            - line-art
            - strokes
            - drawn borders
            - dark object outlines
            - colored contour lines
            - thick or thin edge lines

            Objects must be defined ONLY through:

            - their silhouette
            - color contrast
            - internal color gradients
            - soft shading

            The illustration should never look like a line-drawn cartoon.

            ━━━━━━━━━━━━━━━━━━
            CHARACTER vs OBJECT
            ━━━━━━━━━━━━━━━━━━

            Only Neurous characters or explicitly personified living characters may have faces.

            Ordinary inanimate objects must NOT have:

            - eyes
            - nose
            - mouth
            - eyebrows
            - facial expressions

            Do not anthropomorphize vehicles, machines, buildings, tools, products, money, food, graphs, or other ordinary objects.

            When a Neurous character is present, preserve the character's existing facial style exactly:

            - simple black eyes
            - two small white highlights inside each eye
            - one highlight is pure white
            - the second highlight is slightly softer white

            Do not change the established facial style.

            ━━━━━━━━━━━━━━━━━━
            BACKGROUND
            ━━━━━━━━━━━━━━━━━━

            Keep the background bright, soft, and low in saturation.

            The background should feel airy and calm.

            Use:

            - bright soft colors
            - low saturation
            - subtle color variation
            - soft gradients
            - blurred or softly rendered secondary elements

            Background elements such as clouds, water, plants, bubbles, or environmental objects should also use soft color transitions rather than flat fills.

            They should remain softer and less visually dominant than the main subject.

            Do not create detailed environments.

            ━━━━━━━━━━━━━━━━━━
            IMPORTANT STYLE BOUNDARIES
            ━━━━━━━━━━━━━━━━━━

            The result should NOT look like:

            - a realistic 3D render
            - a 3D product illustration
            - a glossy plastic object
            - a clay model
            - a toy render
            - a generic cartoon
            - a line-art illustration
            - a flat vector illustration

            Do not create realistic materials or realistic lighting.

            Do not use dramatic shadows or glossy reflections.

            The desired visual language is:

            simple rounded shape
            +
            no outline
            +
            vivid color
            +
            very bright soft color areas
            +
            deep same-color shading
            +
            smooth internal gradients
            +
            bright soft background

            The visual depth must come from smooth color transitions inside simple shapes, not from 3D modeling or drawn outlines.

            ━━━━━━━━━━━━━━━━━━
            COMPOSITION
            ━━━━━━━━━━━━━━━━━━

            Create a clean wide composition suitable for a news thumbnail.

            Use one clear focal subject with generous negative space.

            Keep the main subject recognizable when center-cropped into a square.

            Do not place important information extremely close to the left or right edges.

            ━━━━━━━━━━━━━━━━━━
            TEXT
            ━━━━━━━━━━━━━━━━━━

            No text.
            No letters.
            No captions.
            No headlines.
            No labels.
            No logos.
            No watermarks.
            No UI elements.

            ━━━━━━━━━━━━━━━━━━
            ARTICLE INPUT
            ━━━━━━━━━━━━━━━━━━

            Article title:
            %s

            Article context:
            %s
            """;
}