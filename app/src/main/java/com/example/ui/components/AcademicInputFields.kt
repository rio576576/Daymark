package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StoneMuted

fun joinAcademicParts(
    institutionType: String,
    part1: String,
    part2: String,
    part3: String
): String {
    val parts = if (institutionType == "College") {
        listOf(part1.trim(), part2.trim(), part3.trim())
    } else {
        listOf(part1.trim(), part2.trim())
    }.filter { it.isNotEmpty() }
    return parts.joinToString(" / ")
}

fun splitAcademicParts(raw: String): Triple<String, String, String> {
    val segments = raw.split("/").map { it.trim() }
    return Triple(
        segments.getOrElse(0) { "" },
        segments.getOrElse(1) { "" },
        segments.getOrElse(2) { "" }
    )
}

@Composable
fun AutoSlashAcademicFields(
    institutionType: String,
    part1: String,
    part2: String,
    part3: String,
    onPart1Change: (String) -> Unit,
    onPart2Change: (String) -> Unit,
    onPart3Change: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedPreview = joinAcademicParts(institutionType, part1, part2, part3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (institutionType == "College") {
                "Year / Semester / Branch"
            } else {
                "Grade / Section"
            },
            style = MaterialTheme.typography.labelMedium,
            color = StoneMuted
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (institutionType == "College") {
                OutlinedTextField(
                    value = part1,
                    onValueChange = { onPart1Change(it.replace("/", "")) },
                    label = { Text("Year", style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text("2nd yr") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("academic_year_input")
                )
                SlashSeparator()
                OutlinedTextField(
                    value = part2,
                    onValueChange = { onPart2Change(it.replace("/", "")) },
                    label = { Text("Sem", style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text("4 sem") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("academic_sem_input")
                )
                SlashSeparator()
                OutlinedTextField(
                    value = part3,
                    onValueChange = { onPart3Change(it.replace("/", "")) },
                    label = { Text("Branch", style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text("AI") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("academic_branch_input")
                )
            } else {
                OutlinedTextField(
                    value = part1,
                    onValueChange = { onPart1Change(it.replace("/", "")) },
                    label = { Text("Grade", style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text("Grade 12") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("academic_grade_input")
                )
                SlashSeparator()
                OutlinedTextField(
                    value = part2,
                    onValueChange = { onPart2Change(it.replace("/", "")) },
                    label = { Text("Section", style = MaterialTheme.typography.labelSmall) },
                    placeholder = { Text("A") },
                    singleLine = true,
                    colors = rollCallFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("academic_section_input")
                )
            }
        }

        if (formattedPreview.isNotBlank()) {
            Text(
                text = "Auto-formatted: $formattedPreview",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

@Composable
private fun SlashSeparator() {
    Text(
        text = "/",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp)
    )
}
