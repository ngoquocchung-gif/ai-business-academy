package com.ngoquocchung.aikinhdoanhbanhang.core

import kotlinx.serialization.Serializable

@Serializable
data class Industry(
    val id: String, val name: String, val products: List<String>, val price: String,
    val customer: String, val advantage: String, val vars: Map<String, String>,
)

@Serializable
data class PromptItem(
    val id: String, val title: String, val channel: String, val group: String, val template: String,
    val tool: String = "chatgpt", val industry: String = "",
)
@Serializable data class PromptPack(val prompts: List<PromptItem>)

data class Profile(
    val onboarded: Boolean = false, val industry: String = "thoi_trang", val product: String = "", val price: String = "",
    val customer: String = "", val advantage: String = "", val channels: Set<String> = setOf("Facebook"),
)
