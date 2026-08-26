package com.bazrkar.perpwalletapp.academy

import android.content.Context

class AcademyRepository(context: Context) {

    private val prefs = context.getSharedPreferences(
        "bazr_academy_local",
        Context.MODE_PRIVATE
    )

    fun isLessonCompleted(lessonId: Int): Boolean {
        return prefs.getBoolean("lesson_$lessonId", false)
    }

    fun setLessonCompleted(
        lessonId: Int,
        completed: Boolean
    ) {
        prefs.edit()
            .putBoolean("lesson_$lessonId", completed)
            .apply()
    }

    fun completedLessonCount(courseId: Int): Int {
        return AcademyCatalog
            .lessonsForCourse(courseId)
            .count { isLessonCompleted(it.id) }
    }

    fun totalCompletedLessons(): Int {
        return AcademyCatalog.courses.sumOf {
            completedLessonCount(it.id)
        }
    }

    fun totalLessons(): Int {
        return AcademyCatalog.courses.sumOf {
            it.lessons
        }
    }

    fun overallProgress(): Float {
        val total = totalLessons()

        if (total == 0) return 0f

        return totalCompletedLessons()
            .toFloat()
            .div(total.toFloat())
    }

    fun resetProgress() {
        prefs.edit().clear().apply()
    }
}
