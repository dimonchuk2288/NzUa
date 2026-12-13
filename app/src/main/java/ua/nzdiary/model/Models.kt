package ua.nzdiary.model

data class Student(val fio: String, val className: String)

data class Subject(
    val name: String,
    val room: String,
    val teacher: String,
    val marks: List<String>,
    val homework: List<String>
)

data class DayCall(
    val number: Int,
    val start: String,
    val end: String,
    val subjects: List<Subject>
)

data class SubjectGrades(
    val name: String,
    val marks: List<Pair<String, String>>  // (оцінка, тип роботи)
)

data class Performance(
    val subjects: List<SubjectGrades>,
    val missedLessons: Int
)
