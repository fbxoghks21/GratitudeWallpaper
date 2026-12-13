package com.lien.gratitudewall

import java.text.NumberFormat
import java.util.Locale

/**
 * 기부 정보. 지금은 모두 자리표시예요: 실제 기부처와 금액이 정해지면 여기만 채우면 돼요.
 * 비어 있으면 화면에는 "곧 정해져요 / 곧 공개돼요"로 보여요.
 *
 * 광고 정책·기부금품법 메모 (법률 자문 아님):
 *  - "광고를 보면 기부돼요"처럼 광고 시청과 기부를 잇는 말은 쓰지 않아요.
 *  - "이 앱은 수익의 일부를 기부해요"처럼 앱 단위로만 말해요.
 *  - 금액은 실제로 기부한 뒤에만 더해요 (예상 금액, 광고 횟수로 계산한 금액은 쓰지 않아요).
 */
object Donation {
    /** 이번 달 기부처 이름 (예: "OO 바다 살리기 단체") */
    const val RECIPIENT_KO = ""
    const val RECIPIENT_VI = ""

    /** 기부처 소개 한두 줄 */
    const val STORY_KO = ""
    const val STORY_VI = ""

    /** 이 앱이 지금까지 실제로 기부한 금액 (원). 0이면 "곧 공개돼요" */
    const val TOTAL_KRW = 0L

    /** 지난달 실제로 기부한 금액 (원)과 그 달 이름 (예: "2026년 11월") */
    const val LAST_MONTH_KRW = 0L
    const val LAST_MONTH_LABEL_KO = ""
    const val LAST_MONTH_LABEL_VI = ""

    /** 기부 영수증을 볼 수 있는 주소 (https). 비어 있으면 버튼이 흐리게 보여요 */
    const val RECEIPT_URL = ""

    fun recipient(lang: String): String = if (lang == "vi") RECIPIENT_VI else RECIPIENT_KO
    fun story(lang: String): String = if (lang == "vi") STORY_VI else STORY_KO
    fun lastMonthLabel(lang: String): String = if (lang == "vi") LAST_MONTH_LABEL_VI else LAST_MONTH_LABEL_KO

    fun won(v: Long): String = "₩" + NumberFormat.getNumberInstance(Locale.KOREA).format(v)
}
