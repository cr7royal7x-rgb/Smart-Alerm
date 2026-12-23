package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    /**
     * Bitmask for repeat weekdays:
     * Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64. 0 = one-time alarm.
     */
    val repeatDaysMask: Int = 0,
    val soundUri: String = "",
    val soundTitle: String = "Default Alarm",
    val vibrate: Boolean = true,
    val gradualVolume: Boolean = true,
    val gradualDurationSeconds: Int = 30,
    /** -1 uses global default snooze duration from Settings */
    val snoozeMinutes: Int = -1,
    val snoozeUntilMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

object WeekdayMask {
    const val MON = 1 shl 0
    const val TUE = 1 shl 1
    const val WED = 1 shl 2
    const val THU = 1 shl 3
    const val FRI = 1 shl 4
    const val SAT = 1 shl 5
    const val SUN = 1 shl 6
    const val WEEKDAYS = MON or TUE or WED or THU or FRI
    const val WEEKENDS = SAT or SUN
    const val EVERY_DAY = WEEKDAYS or WEEKENDS

    val orderedDays = listOf(
        MON to "M",
        TUE to "T",
        WED to "W",
        THU to "T",
        FRI to "F",
        SAT to "S",
        SUN to "S"
    )

    val orderedFullNames = listOf(
        MON to "Mon",
        TUE to "Tue",
        WED to "Wed",
        THU to "Thu",
        FRI to "Fri",
        SAT to "Sat",
        SUN to "Sun"
    )

    fun formatMask(mask: Int): String {
        return when (mask) {
            0 -> "Once"
            EVERY_DAY -> "Every day"
            WEEKDAYS -> "Weekdays"
            WEEKENDS -> "Weekends"
            else -> orderedFullNames
                .filter { (bit, _) -> (mask and bit) != 0 }
                .joinToString(", ") { it.second }
        }
    }

    fun calendarDayToMask(calendarDayOfWeek: Int): Int {
        return when (calendarDayOfWeek) {
            java.util.Calendar.MONDAY -> MON
            java.util.Calendar.TUESDAY -> TUE
            java.util.Calendar.WEDNESDAY -> WED
            java.util.Calendar.THURSDAY -> THU
            java.util.Calendar.FRIDAY -> FRI
            java.util.Calendar.SATURDAY -> SAT
            java.util.Calendar.SUNDAY -> SUN
            else -> MON
        }
    }
}
