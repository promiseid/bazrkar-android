package com.bazrkar.perpwalletapp.academy

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class AcademyCourse(
    val id: Int,
    val title: String,
    val subtitle: String,
    val lessons: Int,
    val completedLessons: Int = 0,
    val premium: Boolean = false
)

data class AcademyLesson(
    val id: Int,
    val courseId: Int,
    val title: String,
    val minutes: Int,
    val free: Boolean = true,
    val content: String = "",
    val keyPoints: List<String> = emptyList(),
    val quizQuestion: String = "",
    val quizAnswer: String = ""
)

object AcademyCatalog {

    var courses: List<AcademyCourse> = emptyList()
        private set

    private val lessonsByCourse = mutableMapOf<Int, List<AcademyLesson>>()

    private var initialized = false

    fun initialize(context: Context) {

        if (initialized) return

        val json = context.assets
            .open("academy_courses.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val root = JSONObject(json)
        val courseArray = root.getJSONArray("courses")

        val parsedCourses = mutableListOf<AcademyCourse>()

        for (i in 0 until courseArray.length()) {

            val courseJson = courseArray.getJSONObject(i)

            val courseId = courseJson.getInt("id")
            val lessonArray = courseJson.getJSONArray("lessons")

            val lessons = mutableListOf<AcademyLesson>()

            for (j in 0 until lessonArray.length()) {

                val lessonJson = lessonArray.getJSONObject(j)

                val pointsJson =
                    lessonJson.optJSONArray("keyPoints") ?: JSONArray()

                val keyPoints = buildList {
                    for (k in 0 until pointsJson.length()) {
                        add(pointsJson.getString(k))
                    }
                }

                lessons += AcademyLesson(
                    id = lessonJson.getInt("id"),
                    courseId = courseId,
                    title = lessonJson.getString("title"),
                    minutes = lessonJson.getInt("minutes"),
                    free = lessonJson.optBoolean("free", true),
                    content = lessonJson.optString("content", ""),
                    keyPoints = keyPoints,
                    quizQuestion = lessonJson.optString("quizQuestion", ""),
                    quizAnswer = lessonJson.optString("quizAnswer", "")
                )
            }

            lessonsByCourse[courseId] = lessons

            parsedCourses += AcademyCourse(
                id = courseId,
                title = courseJson.getString("title"),
                subtitle = courseJson.getString("subtitle"),
                lessons = lessons.size,
                premium = courseJson.optBoolean("premium", false)
            )
        }

        courses = parsedCourses
        initialized = true
    }

    fun lessonsForCourse(courseId: Int): List<AcademyLesson> {
        return lessonsByCourse[courseId].orEmpty()
    }

    fun lessonById(lessonId: Int): AcademyLesson? {
        return lessonsByCourse.values
            .flatten()
            .firstOrNull { it.id == lessonId }
    }
}
