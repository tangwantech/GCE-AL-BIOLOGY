package com.example.gcealbiology.repository

import android.content.Context
import com.example.gcealbiology.AssertReader
import com.example.gcealbiology.datamodels.Lesson
import com.example.gcealbiology.datamodels.SyllabusData
import com.google.gson.Gson

class SyllabusRepository {
    private lateinit var syllabusData: SyllabusData
    fun loadSyllabusFromAssert(context: Context){
        val syllabusJson = AssertReader.getJsonFromAssets(context, "syllabus.json")!!
        initSyllabusData(syllabusJson)

    }

    private fun initSyllabusData(str: String){
        syllabusData = Gson().fromJson(str, SyllabusData::class.java)
    }

    fun getChapterNamesForClassAt(classIndex: Int): List<String>{
        return syllabusData.syllabus[classIndex].chapters.map { it.chapter }
    }

    fun getChapterLessonsAt(classIndex: Int, chapterIndex: Int): List<Lesson>{
        return syllabusData.syllabus[classIndex].chapters[chapterIndex].lessons
    }

    fun getClassNameAt(classIndex: Int): String {
        return syllabusData.syllabus[classIndex].className
    }

    fun getChapterNameAt(classIndex: Int, chapterIndex: Int): String {
        return syllabusData.syllabus[classIndex].chapters[chapterIndex].chapter
    }
}
