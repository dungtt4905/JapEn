package com.funnylanguage.app.domain

enum class ActivityKind(val area: Area) {
    JA_VOCAB(Area.JA),
    JA_KANJI(Area.JA),
    N2_GRAMMAR(Area.JA),
    N2_READING(Area.JA),
    N2_LISTENING(Area.JA),
    EN_VOCAB(Area.EN),
    TOEIC_GRAMMAR(Area.EN),
    BJT_VOCAB(Area.BJT),
    BJT_PRACTICE(Area.BJT),
    LOGI_VOCAB(Area.LOGI),
    LOGI_PRACTICE(Area.LOGI),
    ZH_VOCAB(Area.ZH),
    ZH_PRACTICE(Area.ZH),
}

enum class N2Skill(val kind: ActivityKind) {
    GRAMMAR(ActivityKind.N2_GRAMMAR),
    READING(ActivityKind.N2_READING),
    LISTENING(ActivityKind.N2_LISTENING),
}

enum class Habit(val area: Area) {
    JA_VOCAB(Area.JA),
    JA_KANJI(Area.JA),
    N2_SKILL(Area.JA),
    TOEIC(Area.EN),
    BJT(Area.BJT),
    LOGI(Area.LOGI),
    ZH(Area.ZH),
}
