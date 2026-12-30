package com.example.gcealbiology.datamodels
import java.io.Serializable
data class ExamTypeData(val title: String, val examItems: ArrayList<ExamItemData>):Serializable
