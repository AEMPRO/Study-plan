package com.example.data

import android.content.Context
import org.json.JSONArray
import kotlin.math.max
import kotlin.math.roundToInt

object AssetCatalogLoader {

    fun loadLecturesFromAssets(context: Context): List<LectureSeed> {
        return try {
            val raw = context.assets.open("lectures.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            val result = mutableListOf<LectureSeed>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                val plannedMins = obj.optDouble("plannedMinutes", 240.0)
                val minMins = obj.optDouble("minMinutes", max(90.0, plannedMins * 0.72))
                val normalHours = ((plannedMins / 60.0) * 100.0).roundToInt() / 100.0
                val minHours = ((minMins / 60.0) * 100.0).roundToInt() / 100.0
                val extraLinks = DefaultCatalog.EXTRA_LINKS_BY_ID[id].orEmpty()
                result.add(
                    LectureSeed(
                        id = id,
                        subject = Subject.fromKey(obj.optString("subject")),
                        title = obj.optString("title").trim(),
                        hours = normalHours,
                        normalHours = normalHours,
                        minHours = minHours,
                        pagesRef = obj.optString("pagesRef").trim(),
                        link = obj.optString("youtube").trim(),
                        extraLinks = extraLinks
                    )
                )
            }
            result.ifEmpty { DefaultCatalog.LECTURES }
        } catch (_: Exception) {
            DefaultCatalog.LECTURES
        }
    }

    fun loadQuestionsFromAssets(context: Context): List<QuestionItem> {
        return try {
            val raw = context.assets.open("questions.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            val result = ArrayList<QuestionItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val stem = obj.optString("stem").trim()
                if (stem.isEmpty()) continue
                val optsArr = obj.optJSONArray("options")
                val options = mutableListOf<String>()
                if (optsArr != null) {
                    for (j in 0 until optsArr.length()) {
                        val opt = optsArr.optString(j).trim()
                        if (opt.isNotEmpty()) options.add(opt)
                    }
                }
                if (options.isEmpty()) continue
                val rawAns = if (obj.isNull("answer")) null else obj.optString("answer").trim().ifEmpty { null }
                val conf = if (obj.isNull("answer_confidence")) null else obj.optDouble("answer_confidence")
                val source = if (obj.isNull("answer_source")) null else obj.optString("answer_source").trim().ifEmpty { null }
                val lecId = if (obj.isNull("lecture_id")) null else obj.optString("lecture_id").trim().ifEmpty { null }
                val occurrences = obj.optInt("occurrences", 1).coerceAtLeast(1)
                result.add(
                    QuestionItem(
                        id = i + 1,
                        stem = stem,
                        options = options,
                        answer = rawAns?.uppercase(),
                        answerConfidence = conf,
                        answerSource = source,
                        subject = Subject.fromKey(obj.optString("subject")),
                        lectureId = lecId,
                        occurrences = occurrences
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
