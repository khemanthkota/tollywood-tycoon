package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EmpireManagerDashboard(save: Save, onHire: (Department) -> Unit,
    onTrain: (String) -> Unit, onDismiss: (String) -> Unit) {
    Text("Department managers", style = MaterialTheme.typography.titleLarge)
    val canChange = save.canChangeManagers()
    val available = save.studioCashPlan().spendable
    var showDepartments by remember { mutableStateOf(false) }
    var exit by remember { mutableStateOf<String?>(null) }
    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmpireMetric("Managers", "${save.managers.size}/${Department.entries.size}", EmpireMint, Modifier.weight(1f))
            EmpireMetric("Base monthly wages", CineCredits.lakh(save.managers.sumOf { it.salary }), EmpireLilac, Modifier.weight(1f))
        }
        Text(if (save.career.completed < 5) "Managers unlock after five films."
            else if (!canChange) "Finish or cancel productions to change managers."
            else "Managers recommend crew choices and help with studio decisions.", style = MaterialTheme.typography.bodySmall)
        if (save.career.completed >= 5 || save.managers.isNotEmpty()) {
            OutlinedButton(onClick = { showDepartments = !showDepartments }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showDepartments) "Hide departments" else "Manage departments")
            }
        }
    }
    if (showDepartments) Department.entries.forEach { department ->
        val manager = save.managers.firstOrNull { it.department == department }
        EmpirePanel(Modifier.fillMaxWidth(), accent = if (manager == null) EmpireLilac else EmpireMint) {
            Text(performanceLabel(department.name), style = MaterialTheme.typography.titleMedium)
            if (manager == null) {
                val reserve = save.managerHiringReserve(department)
                Text("Recruitment ${CineCredits.lakh(MANAGER_HIRE_COST)} · Base wage 5K CC/month")
                Text("Additional next-bill reserve · ${CineCredits.lakh(reserve)}", style = MaterialTheme.typography.bodySmall)
                Button(enabled = canChange && available >= MANAGER_HIRE_COST + reserve,
                    onClick = { onHire(department) }) { Text("Hire manager") }
            } else {
                Text("Skill ${manager.skill}/100 · Reliability ${manager.reliability}/100")
                LinearProgressIndicator(progress = { manager.skill / 100f }, modifier = Modifier.fillMaxWidth())
                Text("Experience ${manager.experience} · ${CineCredits.lakh(manager.salary)} base wage/month")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(enabled = canChange && available >= manager.salary.toLong() * 2,
                        onClick = { onTrain(manager.id) }) { Text("Train · ${CineCredits.lakh(manager.salary * 2)}") }
                    TextButton(enabled = canChange, onClick = { exit = manager.id }) { Text("Dismiss") }
                }
            }
        }
    }
    exit?.let { id ->
        val selected = save.managers.firstOrNull { it.id == id }
        if (selected != null) AlertDialog(onDismissRequest = { exit = null },
            title = { Text("Dismiss manager?") },
            text = { Text("${performanceLabel(selected.department.name)} will leave the studio. Their skill and experience will be lost, and future payroll will decrease.") },
            confirmButton = { TextButton(enabled = canChange, onClick = { onDismiss(id); exit = null }) { Text("Confirm dismissal") } },
            dismissButton = { TextButton(onClick = { exit = null }) { Text("Cancel") } })
    }
}

@Composable
internal fun EmpireTalentAgreements(save: Save, roster: List<Talent>, onProfile: (Talent) -> Unit,
    onSign: (Talent) -> Unit) {
    Text("Talent agreements", style = MaterialTheme.typography.titleLarge)
    val agreements = save.contracts.filter { it.studio == "player" }
    val active = agreements.filter { it.agreementState(save.gameDay) == TalentAgreementState.ACTIVE }
        .sortedBy { it.expiresDay }
    val prior = agreements.filter { it.agreementState(save.gameDay) != TalentAgreementState.ACTIVE }
        .sortedByDescending { it.expiresDay }
    val canSign = save.career.completed >= 5 && save.pending == null && save.slots.movies.isEmpty()
    var showPast by remember { mutableStateOf(false) }
    var showMarket by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var candidate by remember { mutableStateOf<Talent?>(null) }
    EmpirePanel(Modifier.fillMaxWidth(), accent = EmpireLilac) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmpireMetric("Active agreements", "${active.size}", EmpireMint, Modifier.weight(1f))
            EmpireMetric("Films remaining", "${active.sumOf { it.remainingFilms }}", EmpireLilac, Modifier.weight(1f))
        }
        if (active.isEmpty()) Text("No active talent agreements.")
        if (save.career.completed < 5) Text("Multi-film agreements unlock after five films.")
        else if (!canSign) Text("Existing agreements remain visible during production. Finish all productions to sign a new one.")
    }
    active.forEach { agreement -> TalentAgreementCard(agreement, save.gameDay, onProfile) }
    if (prior.isNotEmpty()) {
        TextButton(onClick = { showPast = !showPast }) {
            Text(if (showPast) "Hide past agreements" else "Past agreements (${prior.size})")
        }
        if (showPast) prior.forEach { TalentAgreementCard(it, save.gameDay, onProfile) }
    }
    if (canSign) {
        OutlinedButton(onClick = { showMarket = !showMarket }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showMarket) "Hide available talent" else "Find talent agreements")
        }
        if (showMarket) {
            OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
                label = { Text("Search talent") }, modifier = Modifier.fillMaxWidth())
            val available = roster.filter { talent ->
                active.none { it.talent == talent.name } && talent.displayName.contains(query.trim(), ignoreCase = true)
            }
            if (available.isEmpty()) Text("No available talent matches.")
            EmpireRosterPages(available) { talent ->
                EmpirePanel(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { onProfile(talent) }) { Text(talent.displayName) }
                    Text("Signing ${CineCredits.lakh(talent.fee / 2)} · ${CineCredits.lakh(talent.fee * 80 / 100)} per film",
                        style = MaterialTheme.typography.bodySmall)
                    Button(enabled = save.studioCashPlan().spendable >= talent.fee / 2,
                        onClick = { candidate = talent }) { Text("Review agreement") }
                }
            }
        }
    }
    candidate?.let { talent ->
        AlertDialog(onDismissRequest = { candidate = null },
            title = { Text("Sign ${talent.displayName}?") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Signing fee · ${CineCredits.lakh(talent.fee / 2)}")
                Text("Contracted fee · ${CineCredits.lakh(talent.fee * 80 / 100)} per film")
                Text("Up to 3 films · expires ${empireCalendarDate(save.gameDay + 360)}")
                Text("Discounts apply to eligible lead roles at premiere while the agreement is active. Unused films expire; the signing fee is paid now.")
            } },
            confirmButton = { Button(enabled = canSign && save.studioCashPlan().spendable >= talent.fee / 2,
                onClick = { onSign(talent); candidate = null }) { Text("Confirm signing") } },
            dismissButton = { TextButton(onClick = { candidate = null }) { Text("Cancel") } })
    }
}

@Composable
internal fun TalentAgreementCard(agreement: TalentContract, day: Int, onProfile: (Talent) -> Unit) {
    val talent = Talent.entries.firstOrNull { it.name == agreement.talent }
    val status = agreement.agreementState(day)
    EmpirePanel(Modifier.fillMaxWidth(), accent = if (status == TalentAgreementState.ACTIVE) EmpireMint else EmpireLilac) {
        Text(talent?.displayName ?: agreement.talent, style = MaterialTheme.typography.titleMedium)
        Text("${status.label} · ${agreement.remainingFilms} films left · ${CineCredits.lakh(agreement.fee)} per film")
        Text("Expires ${empireCalendarDate(agreement.expiresDay)}", style = MaterialTheme.typography.bodySmall)
        if (status == TalentAgreementState.ACTIVE) {
            val daysLeft = agreement.expiresDay - day
            Text("$daysLeft ${if (daysLeft == 1) "day" else "days"} left · Signing fee paid ${CineCredits.lakh(agreement.advance)}",
                style = MaterialTheme.typography.bodySmall)
        }
        talent?.let { TextButton(onClick = { onProfile(it) }) { Text("Profile") } }
    }
}
