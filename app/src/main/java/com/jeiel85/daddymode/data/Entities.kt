package com.jeiel85.daddymode.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 알림을 맡은 까닭. */
enum class Reason {
    /** 회사 앱이 보냈다. */
    WORK,
    /** 제목이나 방 이름에 맡길 말이 들어 있다. */
    WORD,
    /** 휴대폰을 내려놓은 동안 왔다. */
    REST,
}

/** 맡아 둔 알림. 며칠 지나면 저절로 지워진다. */
@Entity(tableName = "held", indices = [Index("at")])
data class Held(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val app: String,
    val title: String,
    val text: String,
    val at: Long,
    val reason: Reason,
    val seen: Boolean = false,
)

/** 휴대폰을 켜서 끌 때까지. 가족 시간에 걸친 것만 남긴다. */
@Entity(tableName = "looks", indices = [Index("start")])
data class Look(@PrimaryKey(autoGenerate = true) val id: Long = 0, val start: Long, val end: Long)

/** 휴대폰을 내려놓은 한 번. */
@Entity(tableName = "rests")
data class Rest(@PrimaryKey(autoGenerate = true) val id: Long = 0, val start: Long, val end: Long, val looks: Int)

/** 퇴근길에 챙길 것. [days]는 요일 자리마다 1비트이고 0이면 한 번만 한다. */
@Entity(tableName = "errands")
data class Errand(@PrimaryKey(autoGenerate = true) val id: Long = 0, val text: String, val days: Int = 0, val doneOn: String = "")

/** 1.0에서 적은 하루. 읽기만 한다. */
@Entity(tableName = "old_records")
data class OldRecord(@PrimaryKey val date: String, val text: String)

data class House(
    val held: List<Held> = emptyList(),
    val looks: List<Look> = emptyList(),
    val rests: List<Rest> = emptyList(),
    val errands: List<Errand> = emptyList(),
    val old: List<OldRecord> = emptyList(),
)
