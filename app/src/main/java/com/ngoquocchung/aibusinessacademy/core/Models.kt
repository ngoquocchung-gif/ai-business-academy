package com.ngoquocchung.aibusinessacademy.core

import kotlinx.serialization.Serializable

@Serializable
data class Industry(
    val id: String, val name: String, val products: List<String>, val price: String,
    val customer: String, val advantage: String, val vars: Map<String, String>,
)

@Serializable data class Course(val id: String, val name: String, val count: Int)

@Serializable
data class LessonMeta(
    val id: String, val courseId: String, val order: Int, val title: String,
    val minutes: Int = 10, val free: Boolean = false, val version: Int = 1, val sha256: String = "",
)

@Serializable
data class Catalog(
    val contentVersion: Int, val totalLessons: Int, val totalPrompts: Int,
    val courses: List<Course>, val lessons: List<LessonMeta>,
)

@Serializable data class Opt(val text: String, val ok: Boolean, val why: String)
@Serializable data class Scene(val start: Int, val end: Int, val name: String, val shoot: String, val say: String)
@Serializable data class Chat(
    val name: String, val message: String, val good: String, val bad: String, val whyGood: String, val whyBad: String,
)
@Serializable data class Day(val title: String, val detail: String, val uses: String, val channel: String)

/** Một màn hình trong bài. [type]: intro, guide, form, prompt, sample, choice, compare, timeline, chat, plan, result, checklist. */
@Serializable
data class Step(
    val type: String, val title: String, val body: String = "", val example: String = "", val tip: String = "",
    val template: String = "", val tool: String = "chatgpt", val saveTitle: String = "",
    val bullets: List<String> = emptyList(), val options: List<Opt> = emptyList(), val scenes: List<Scene> = emptyList(),
    val chats: List<Chat> = emptyList(), val days: List<Day> = emptyList(),
)

@Serializable
data class Lesson(
    val id: String, val version: Int, val courseId: String, val order: Int, val title: String, val goal: String,
    val outcome: String, val minutes: Int, val tool: String, val free: Boolean, val steps: List<Step>,
    val industries: List<String> = emptyList(),
)

@Serializable
data class PromptItem(
    val id: String, val title: String, val channel: String, val group: String, val template: String,
    val tool: String = "chatgpt", val lessonId: String = "", val industry: String = "",
)
@Serializable data class PromptGoal(val id: String, val name: String, val template: String)
@Serializable data class PromptPack(val prompts: List<PromptItem>, val goals: List<PromptGoal> = emptyList())

data class Profile(
    val onboarded: Boolean = false, val industry: String = "thoi_trang", val product: String = "", val price: String = "",
    val customer: String = "", val advantage: String = "", val channels: Set<String> = setOf("Facebook"),
    val level: String = "Chưa dùng bao giờ", val goal: String = "Viết bài nhanh hơn",
)
