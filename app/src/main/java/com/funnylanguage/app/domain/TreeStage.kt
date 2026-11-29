package com.funnylanguage.app.domain

/** Cây của một khu học lớn theo chuỗi ngày hiện tại; đứt chuỗi thì trồng lại từ hạt. */
enum class TreeStage(val fromDays: Int) {
    SEED(0),
    SPROUT(1),
    SAPLING(7),
    TREE(30);

    val next: TreeStage? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun of(streakDays: Int): TreeStage = entries.last { streakDays >= it.fromDays || it == SEED }
    }
}
