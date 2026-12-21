package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private enum class CrewPlanReview(val label: String) {
    FILL("Auto-plan open roles"),
    OPTIMIZE("Optimize crew bookings"),
}

private fun Enum<*>.crewLabel(): String =
    name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmpireCraftSourcing(
    stage: CraftStage,
    plan: CraftSourcingPlan,
    craftBudget: Long,
    filmBudget: Int,
    market: CraftQuoteMarket,
    difficulty: EconomicDifficulty,
    planningBudget: Long = craftBudget,
    production: Production? = null,
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
    onApplyPlan: (CraftSourcingPlan) -> Unit,
    onDismiss: () -> Unit,
) {
    var review by remember { mutableStateOf<CrewPlanReview?>(null) }
    var previousPlan by remember { mutableStateOf(plan) }
    var reaction by remember { mutableStateOf<StudioDialogue?>(null) }
    LaunchedEffect(plan) {
        if (plan != previousPlan) {
            reaction = production?.crewReaction(previousPlan, plan)
            previousPlan = plan
        }
    }
    var planningStage by remember(stage) { mutableStateOf(stage) }
    var openRole by remember(planningStage) { mutableStateOf<FilmCraft?>(null) }
    var openDepartment by remember(planningStage) { mutableStateOf<Department?>(null) }
    val remainingRoles = FilmCraft.entries.filter { it.stage.ordinal >= stage.ordinal }
    val blocked = remainingRoles.filter { isBlockedInHouse(it, plan, market) }
    val missing = remainingRoles.filter { market.requiresOwnedCrew && it !in plan.assignments }
    val covered = remainingRoles.size - missing.size - blocked.size
    val previewPlan = remember(review, stage, plan, planningBudget, filmBudget, market) {
        when (review) {
            CrewPlanReview.FILL -> plan.autoPlan(stage, planningBudget, filmBudget, market)
            CrewPlanReview.OPTIMIZE -> plan.optimize(stage, planningBudget, filmBudget, market)
            null -> null
        }
    }
    fun back() {
        when {
            review != null -> review = null
            openRole != null -> openRole = null
            openDepartment != null -> openDepartment = null
            else -> onDismiss()
        }
    }

    Dialog(onDismissRequest = ::back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 680.dp).fillMaxWidth(.94f).fillMaxHeight(.91f),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(review?.label ?: openRole?.crewLabel() ?: openDepartment?.crewLabel() ?: "Department sourcing",
                        style = MaterialTheme.typography.titleLarge)
                    Text("$covered / ${remainingRoles.size} covered · ${CineCredits.lakh(plan.cost)} booked",
                        style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(
                        progress = { covered.toFloat() / remainingRoles.size.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Crew target ${CineCredits.lakh(planningBudget.coerceAtLeast(0))} · Cash limit ${CineCredits.lakh(craftBudget.coerceAtLeast(0))}",
                        style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                key(review, planningStage, openRole, openDepartment) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val fundingNote = when {
                            craftBudget < 0 -> "The film and studio bills already exceed available cash. Reduce the film cost or arrange financing."
                            plan.cost > craftBudget -> "Crew commitments exceed the cash limit by ${CineCredits.lakh(plan.cost - craftBudget)}."
                            plan.cost > planningBudget -> "Crew commitments exceed your target by ${CineCredits.lakh(plan.cost - planningBudget)}."
                            else -> null
                        }
                        fundingNote?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        reaction?.let { EmpireCharacterDialogue(it, announce = true) }
                        when {
                            previewPlan != null -> CrewPlanPreview(stage, plan, previewPlan, planningBudget, market)
                            openRole != null || openDepartment != null -> {
                                val roles = openRole?.let(::listOf)
                                    ?: EmpireProductionCrafts.departments(planningStage).getValue(requireNotNull(openDepartment))
                                        .filter { !market.itemized || it !in contractedTalentCrafts }
                                if (openRole == null) {
                                    Text("Assign ${roles.size} jobs together", style = MaterialTheme.typography.titleSmall)
                                    Text(roles.joinToString(" · ") { it.crewLabel() }, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text(crewBookingStatus(roles.single(), plan, market), style = MaterialTheme.typography.bodyMedium)
                                    Text(roles.single().jobExplanation(), style = MaterialTheme.typography.bodySmall)
                                }
                                val suggestion = if (openRole != null && difficulty != EconomicDifficulty.EXPERT) {
                                    plan.recommend(stage, roles.single(), craftBudget, market)
                                        ?.takeUnless { it == plan.assignments[roles.single()] }
                                } else null
                                if (production != null) {
                                    EmpireCharacterDialogue(production.crewDialogue(roles, market, suggestion))
                                } else if (suggestion != null) {
                                    Text("Director suggests ${suggestion.sourceLabel.lowercase()} for this role.",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                CraftSourceChoices(stage, plan, roles, craftBudget, planningBudget, market, difficulty, onAssign)
                            }
                            else -> {
                                Text(
                                    if (missing.isEmpty() && blocked.isEmpty()) "All remaining jobs are covered."
                                    else listOfNotNull(
                                        "${missing.size} open".takeIf { missing.isNotEmpty() },
                                        "${blocked.size} in-house bookings need a replacement".takeIf { blocked.isNotEmpty() },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CrewPlanReview.entries.forEach { option ->
                                        OutlinedButton(onClick = { review = option }) { Text(option.label) }
                                    }
                                }
                                Text("Auto-plan fills open jobs. Optimize can replace future bookings.",
                                    style = MaterialTheme.typography.bodySmall)
                                if (production != null && reaction == null) {
                                    EmpireCharacterDialogue(production.crewDialogue(emptyList(), market, null))
                                }
                                HorizontalDivider()
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CraftStage.entries.drop(stage.ordinal).forEach { phase ->
                                        val needsAttention = (missing + blocked).count { it.stage == phase }
                                        FilterChip(
                                            selected = planningStage == phase,
                                            onClick = { planningStage = phase },
                                            label = { Text(if (needsAttention == 0) phase.crewLabel() else "${phase.crewLabel()} · $needsAttention open") },
                                        )
                                    }
                                }
                                Box(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(12.dp))) {
                                    EmpireStageScene(planningStage.ordinal, reducedMotion = LocalEmpireReducedMotion.current, hero = true)
                                    Text(planningStage.crewLabel(), modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                                        color = Color(0xFFFFD88A), style = MaterialTheme.typography.titleLarge)
                                }
                                market.stageStarts[planningStage]?.let { start ->
                                    Text("Planned start · ${empireCalendarDate(start)}", style = MaterialTheme.typography.bodySmall)
                                }
                                EmpireProductionCrafts.departments(planningStage).forEach { (department, roles) ->
                                    HorizontalDivider()
                                    val readyCount = roles.count { it !in missing && it !in blocked }
                                    Text("${department.crewLabel()} · $readyCount/${roles.size} covered", style = MaterialTheme.typography.titleSmall)
                                    roles.sortedBy { it !in missing && it !in blocked }.chunked(2).forEach { rowRoles ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            rowRoles.forEach { role ->
                                                val needsAttention = role in missing || role in blocked
                                                Card(onClick = { openRole = role }, modifier = Modifier.weight(1f),
                                                    colors = CardDefaults.cardColors(containerColor = if (needsAttention) Color(0xFF4C2933) else Color(0xFF223F3C)),
                                                    border = BorderStroke(1.dp, if (needsAttention) Color(0xFFE7A45F) else Color(0xFF79CBA0))) {
                                                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text(role.crewLabel(), color = Color.White, style = MaterialTheme.typography.titleSmall)
                                                        Text(if (needsAttention) "! Review booking" else "✓ Covered", color = if (needsAttention) Color(0xFFFFD195) else Color(0xFFA3E8BC),
                                                            style = MaterialTheme.typography.labelSmall)
                                                        Text(crewBookingStatus(role, plan, market), color = Color(0xFFF5E7D3), style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                            if (rowRoles.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                    if (roles.count { !market.itemized || it !in contractedTalentCrafts } > 1) {
                                        TextButton(onClick = { openDepartment = department }) { Text("Assign ${department.crewLabel().lowercase()} together") }
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = ::back) {
                        Text(if (review != null || openRole != null || openDepartment != null) "Back" else "Close")
                    }
                    if (previewPlan != null) {
                        Button(
                            enabled = previewPlan != plan,
                            onClick = { onApplyPlan(previewPlan); review = null },
                        ) { Text("Confirm crew plan") }
                    }
                }
            }
        }
    }
}

private fun crewBookingStatus(role: FilmCraft, plan: CraftSourcingPlan, market: CraftQuoteMarket): String {
    val source = plan.assignments[role]
        ?: return if (market.requiresOwnedCrew) "Assignment missing" else "Base production crew"
    if (isBlockedInHouse(role, plan, market)) return "In-house crew unavailable · change booking"
    val quote = plan.quote(role, source, market)
    return "${quote?.supplier ?: source.sourceLabel} · ${CineCredits.lakh(quote?.fee ?: 0)}"
}

private fun isBlockedInHouse(role: FilmCraft, plan: CraftSourcingPlan, market: CraftQuoteMarket): Boolean =
    plan.assignments[role] == CraftInvestment.IN_HOUSE && !market.canReserve(role, plan.assignments)

@Composable
private fun CrewPlanPreview(
    stage: CraftStage,
    current: CraftSourcingPlan,
    proposed: CraftSourcingPlan,
    target: Long,
    market: CraftQuoteMarket,
) {
    val roles = FilmCraft.entries.filter { it.stage.ordinal >= stage.ordinal }
    val changed = proposed.changedJobsSince(current, roles)
    val open = roles.filter { market.requiresOwnedCrew && it !in proposed.assignments || isBlockedInHouse(it, proposed, market) }
    var showDetails by remember { mutableStateOf(false) }
    if (changed.isEmpty()) {
        Text("No booking changes to apply.", style = MaterialTheme.typography.titleMedium)
        Text(if (open.isEmpty() && current.cost <= target) "Current bookings already fit the crew target."
            else "Review open jobs, switch to cheaper suppliers, or increase your production target within the cash limit.")
    } else {
        val difference = proposed.cost.toLong() - current.cost
        Text("${CineCredits.lakh(current.cost)} → ${CineCredits.lakh(proposed.cost)} total crew cost", style = MaterialTheme.typography.titleMedium)
        Text(when {
            difference > 0 -> "Adds ${CineCredits.lakh(difference)} to the current plan."
            difference < 0 -> "Reduces commitments by ${CineCredits.lakh(-difference)}."
            else -> "The total commitment stays the same."
        })
        if (proposed.cost > target) Text("This lowers the cost. It remains ${CineCredits.lakh(proposed.cost - target)} above target.",
            color = MaterialTheme.colorScheme.error)
        Text("${changed.size} booking changes · ${open.size} jobs still open", style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = { showDetails = !showDetails }) {
            Text(if (showDetails) "Hide quote details" else "Review quote details")
        }
        if (showDetails) {
            changed.groupBy { it.stage }.forEach { (phase, jobs) ->
                HorizontalDivider()
                Text(phase.crewLabel(), style = MaterialTheme.typography.titleSmall)
                jobs.forEach { role ->
                    Text("${role.crewLabel()} · ${crewBookingStatus(role, proposed, market)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    if (open.isNotEmpty()) {
        HorizontalDivider()
        Text("Jobs still open", style = MaterialTheme.typography.titleSmall)
        Text(open.joinToString(" · ") { it.crewLabel() }, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CraftSourceChoices(
    stage: CraftStage,
    plan: CraftSourcingPlan,
    roles: List<FilmCraft>,
    craftBudget: Long,
    planningBudget: Long,
    market: CraftQuoteMarket,
    difficulty: EconomicDifficulty,
    onAssign: (List<FilmCraft>, CraftInvestment?) -> Unit,
) {
    if (market.itemized && roles.all { it in contractedTalentCrafts }) {
        val source = CraftInvestment.CONTRACTED_TALENT
        Text("Your signed cast or director contract covers this job.")
        OutlinedButton(onClick = { onAssign(roles, source) },
            enabled = roles.any { plan.assignments[it] != source } &&
                plan.assign(stage, roles, source, craftBudget, market) != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Use signed contract · 0K CC") }
        return
    }
    if (!market.requiresOwnedCrew && roles.any { it in plan.assignments }) {
        OutlinedButton(onClick = { onAssign(roles, null) }, modifier = Modifier.fillMaxWidth()) { Text("Use base crew · 0K CC") }
        Text("Release the current booking and use the film's base crew.", style = MaterialTheme.typography.bodySmall)
    }
    if (market.requiresOwnedCrew && roles.size == 1 && roles.single() in market.exemptions) {
        val source = CraftInvestment.EXEMPT
        OutlinedButton(onClick = { onAssign(roles, source) },
            enabled = plan.assign(stage, roles, source, craftBudget, market) != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Skip for this story · 0K CC") }
        Text("This story and its genres do not require this craft.", style = MaterialTheme.typography.bodySmall)
    }
    Text("Choose how to get the crew", style = MaterialTheme.typography.titleSmall)
    Text("Studio equipment and facilities are assets, not people. Hiring staff is separate. Compare the booking fee, availability and quality shown below before choosing.",
        style = MaterialTheme.typography.bodySmall)
    CraftInvestment.sourceOptions.forEach { investment ->
        val quotes = roles.map { role ->
            if (investment == CraftInvestment.IN_HOUSE && market.quote(role, investment) == null) null
            else plan.quote(role, investment, market)
        }
        val allAvailable = quotes.all { it != null }
        val amount = quotes.sumOf { it?.fee ?: 0 }
        val selected = roles.all { plan.assignments[it] == investment }
        val revised = if (allAvailable) plan.assign(stage, roles, investment, craftBudget, market) else null
        val allowed = revised != null
        val rate = difficulty.planningRating(roles.map { market.qualitySignal(it, investment) }.average().toInt())
        val supplier = quotes.singleOrNull()?.supplier
        FilterChip(selected = selected, onClick = { onAssign(roles, investment) }, enabled = allowed && !selected,
            modifier = Modifier.fillMaxWidth(), label = {
                Text(if (allAvailable) listOfNotNull(investment.sourceLabel, "${CineCredits.lakh(amount)}", rate, supplier).joinToString(" · ")
                    else investment.sourceLabel)
            })
        val reason = when {
            !allAvailable && investment == CraftInvestment.IN_HOUSE -> "No free studio crew for this booking."
            !allAvailable -> "No supplier quotes this booking."
            selected -> "Already booked."
            !allowed -> {
                val withoutCashLimit = plan.assign(stage, roles, investment, Long.MAX_VALUE, market)
                if (withoutCashLimit == null) "Not enough crew capacity for this stage."
                else "Exceeds available cash by ${CineCredits.lakh((withoutCashLimit.cost - craftBudget).coerceAtLeast(0))}."
            }
            revised.cost > planningBudget && revised.cost > plan.cost ->
                "Would put the crew plan ${CineCredits.lakh(revised.cost - planningBudget)} above target."
            investment == CraftInvestment.IN_HOUSE -> "Use available studio staff. Wages are paid through studio payroll, not a separate supplier fee."
            else -> "Pay the quoted supplier fee for this film without hiring permanent staff. Compare the displayed quality and budget impact."
        }
        Text(reason, style = MaterialTheme.typography.bodySmall,
            color = if (!allowed && !selected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
