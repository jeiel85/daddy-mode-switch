package com.jeiel85.daddymode.ui

import com.jeiel85.daddymode.InstalledApp
import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.House
import com.jeiel85.daddymode.data.Look
import com.jeiel85.daddymode.data.OldRecord
import com.jeiel85.daddymode.data.Reason
import com.jeiel85.daddymode.data.Rest
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Errands
import com.jeiel85.daddymode.domain.Rules

/** 화면 그림에 쓰는 지어낸 하루. 2026-12-17은 목요일이다. */
object Samples {
    const val TODAY = "2026-12-17"
    fun t(date: String, clock: String) = clock.split(":").let { (h, m) -> Days.at(date, h.toInt() * 60 + m.toInt()) }
    private var next = 0L
    private fun h(app: String, title: String, text: String, clock: String, date: String = TODAY, seen: Boolean = false, reason: Reason = Reason.WORK) = Held(++next, app, title, text, t(date, clock), reason, seen)

    val held = listOf(
        h("메일", "박은정", "[견적서 요청] 금요일까지 회신 부탁드립니다", "19:42"), h("메일", "인사팀", "연말 정산 서류 제출 안내", "18:31"),
        h("회사 메신저", "김 부장", "내일 오전 회의 자료 한 번만 더 봐 주세요", "19:20"), h("회사 메신저", "개발 채널", "이서준: 배포 끝났습니다", "19:05"), h("회사 메신저", "개발 채널", "이서준: 10분 뒤 배포 시작합니다", "18:52"),
        h("회사 메신저", "김 부장", "자료 잘 받았어요", "18:40"), h("회사 메신저", "총무", "건물 주차장 공사로 내일은 지하 2층만 쓸 수 있습니다. 차를 가져오시는 분은 정문 쪽으로 들어와 주세요", "18:12"),
        h("카카오톡", "영업1팀", "내일 점심 어디로 할까요?", "19:31", reason = Reason.WORD),
        h("회사 메신저", "김 부장", "출근하면 잠깐 봅시다", "21:10", "2026-12-16", true), h("쇼핑", "배송 완료", "주문하신 상품을 문 앞에 두었습니다", "20:15", "2026-12-16", true, Reason.REST),
    )

    private fun look(date: String, clock: String, minutes: Int) = t(date, clock).let { Look(start = it, end = it + minutes * 60_000L) }
    val looks = listOf(
        look("2026-12-07", "19:00", 52), look("2026-12-08", "20:00", 41), look("2026-12-09", "19:10", 63), look("2026-12-10", "19:30", 38), look("2026-12-11", "20:30", 45),
        look("2026-12-14", "19:00", 22), look("2026-12-14", "20:40", 9), look("2026-12-15", "18:50", 44), look("2026-12-16", "19:30", 12), look("2026-12-16", "21:00", 6), look(TODAY, "18:40", 4), look(TODAY, "19:15", 3),
    )
    val errands = listOf(Errand(1, "기저귀 한 팩"), Errand(2, "세탁소에서 셔츠 찾기", doneOn = TODAY), Errand(3, "분리수거", Errands.mask(setOf(4))), Errand(4, "학원 데리러 가기", Errands.mask(setOf(2, 5))))
    val rests = listOf(Rest(1, t("2026-12-15", "20:00"), t("2026-12-15", "21:00"), 0), Rest(2, t("2026-12-16", "19:45"), t("2026-12-16", "20:15"), 2))
    val old = listOf(OldRecord("2026-06-20", "스트레스 4점 · 몸 보통 · 마음 좋음\n호흡 1분 30초\n할 일: 책 읽어 주기 (함)"))
    val house = House(held, looks, rests, errands, old)
    val settings = Settings(ready = true, since = "2026-12-07", goal = 30, rules = Rules(setOf("회사 메신저", "메일"), listOf("영업1팀"), listOf("긴급", "어린이집")))
    val apps = listOf(InstalledApp("메일", "메일", true), InstalledApp("회사 메신저", "회사 메신저", true), InstalledApp("은행", "은행", false), InstalledApp("지도", "지도", false), InstalledApp("카카오톡", "카카오톡", false), InstalledApp("사진", "사진", false))
}
