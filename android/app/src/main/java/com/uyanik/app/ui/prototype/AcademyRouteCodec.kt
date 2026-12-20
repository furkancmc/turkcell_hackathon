package com.uyanik.app.ui.prototype

internal sealed interface AcademyRoute {
    data object Home : AcademyRoute
    data class Category(val category: AcademyCategory) : AcademyRoute
    data class Lesson(val lesson: AcademyLesson, val returnCategory: AcademyCategory? = null) : AcademyRoute
}

/**
 * Non-PII saveable representation of [AcademyRoute] holding only static catalog identifiers.
 * Unknown or malformed identifiers safely decode to [AcademyRoute.Home].
 */
internal data class SavedAcademyRoute(
    val kind: String,
    val categoryId: String? = null,
    val lessonId: String? = null,
    val returnCategoryId: String? = null,
)

internal object AcademyRouteCodec {
    const val KIND_HOME = "HOME"
    const val KIND_CATEGORY = "CATEGORY"
    const val KIND_LESSON = "LESSON"

    fun encode(route: AcademyRoute): SavedAcademyRoute = when (route) {
        AcademyRoute.Home -> SavedAcademyRoute(kind = KIND_HOME)
        is AcademyRoute.Category -> SavedAcademyRoute(
            kind = KIND_CATEGORY,
            categoryId = route.category.name,
        )
        is AcademyRoute.Lesson -> SavedAcademyRoute(
            kind = KIND_LESSON,
            lessonId = route.lesson.id,
            returnCategoryId = route.returnCategory?.name,
        )
    }

    fun decode(
        kind: String,
        categoryId: String?,
        lessonId: String?,
        returnCategoryId: String?,
    ): AcademyRoute = when (kind) {
        KIND_CATEGORY -> categoryId?.let { AcademyCatalog.categoryById(it) }
            ?.let { AcademyRoute.Category(it) }
            ?: AcademyRoute.Home
        KIND_LESSON -> {
            val lesson = lessonId?.let { AcademyCatalog.lessonById(it) }
            if (lesson != null) {
                AcademyRoute.Lesson(
                    lesson = lesson,
                    returnCategory = returnCategoryId?.let { AcademyCatalog.categoryById(it) },
                )
            } else {
                AcademyRoute.Home
            }
        }
        else -> AcademyRoute.Home
    }
}
