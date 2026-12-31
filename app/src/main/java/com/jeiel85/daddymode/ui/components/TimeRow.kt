package com.jeiel85.daddymode.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Say

/** 눌러서 시계로 고치는 시각 한 줄. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeRow(label: String, minutes: Int, onChange: (Int) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "고치기") { picking = true }.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(Say.clock(minutes), style = MaterialTheme.typography.titleLarge)
    }
    if (picking) {
        val state = rememberTimePickerState(minutes / 60, minutes % 60, is24Hour = false)
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(label, style = MaterialTheme.typography.titleLarge) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) { TimePicker(state) } },
            confirmButton = { TextButton({ onChange(state.hour * 60 + state.minute); picking = false }) { Text("고르기") } },
            dismissButton = { TextButton({ picking = false }) { Text("취소") } },
        )
    }
}

/** 요일 고르기. 월요일부터 놓는다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeekdayRow(days: Set<Int>, modifier: Modifier = Modifier, onChange: (Set<Int>) -> Unit) = FlowRow(
    modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    listOf(1, 2, 3, 4, 5, 6, 0).forEach { day -> Choice(Days.WEEKDAYS[day].toString(), day in days, { onChange(if (day in days) days - day else days + day) }, multiple = true) }
}
