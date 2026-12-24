package com.khemanthkota.tollywoodtycoon.empire

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R

private val CoinGold = Color(0xFFFFCF68)
private val RentGreen = Color(0xFF1F7A45)

@get:DrawableRes
private val EmpireCampusBuilding.picture: Int get() = when (this) {
    EmpireCampusBuilding.SOUNDSTAGE -> R.drawable.empire_asset_studio
    EmpireCampusBuilding.CAMERA -> R.drawable.empire_asset_camera
    EmpireCampusBuilding.SOUND -> R.drawable.empire_asset_sound
    EmpireCampusBuilding.OFFICE -> R.drawable.empire_asset_sets
    EmpireCampusBuilding.COSTUME -> R.drawable.empire_asset_costume
    EmpireCampusBuilding.EDITING -> R.drawable.empire_asset_post
    EmpireCampusBuilding.RELEASE -> R.drawable.empire_asset_distribution
}

@Composable
private fun Coin(modifier: Modifier = Modifier) = Canvas(modifier) {
    drawCircle(Color(0xFFB9771B))
    drawCircle(CoinGold, radius = size.minDimension * .43f)
    drawCircle(Color(0xFFB9771B), radius = size.minDimension * .20f)
    drawCircle(Color(0xFFFFF0B8), radius = size.minDimension * .07f, center = Offset(size.width * .34f, size.height * .30f))
}

/** A coin bubble that floats over a building while rent is waiting. Tapping any one collects from all of them. */
@Composable
internal fun RentBubble(amount: Long, label: String, modifier: Modifier = Modifier, onCollect: () -> Unit) {
    val still = LocalEmpireReducedMotion.current
    val lift = if (still) null else rememberInfiniteTransition(label = "Rent").animateFloat(0f, 1f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "Rent bubble")
    Row(modifier.graphicsLayer { translationY = -(lift?.value ?: 0f) * 4.dp.toPx() }
        .clip(RoundedCornerShape(10.dp)).background(RentGreen)
        .border(1.dp, CoinGold, RoundedCornerShape(10.dp))
        .clickable(onClickLabel = "Collect all rent", onClick = onCollect)
        .semantics { contentDescription = "$label rent ${CineCredits.lakh(amount)}" }
        .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Coin(Modifier.size(18.dp))
        Text(CineCredits.lakh(amount), color = Color.White,
            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun YardTile(title: String, note: String, @DrawableRes picture: Int, dimmed: Boolean, tag: String,
    onOpen: () -> Unit, modifier: Modifier, bubble: @Composable BoxScope.() -> Unit) {
    Box(modifier.height(122.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen).testTag(tag)) {
        Image(painterResource(picture), contentDescription = null, contentScale = ContentScale.Crop,
            alpha = if (dimmed) .35f else 1f, modifier = Modifier.matchParentSize())
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color(0xD0181322)).padding(6.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(note, color = Color(0xFFFFDF9A), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        bubble()
    }
}

private fun conditionLabel(condition: Int): String = if (condition < CLOSED_CONDITION) "Closed" else "$condition%"

@Composable
private fun ColumnScope.BuildingCarePanel(save: Save, onChange: (Save?, String) -> Unit) {
    HorizontalDivider()
    EmpireSection("Building care", "Buildings wear out as game days pass. Full care keeps them good for years. Half care and no care cost less now but wear them out faster, and unpaid bills count as no care. Below $GOOD_CONDITION% a building gives smaller savings and less rent. Below $CLOSED_CONDITION% it closes until you repair it.")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CarePlan.entries.forEach { plan ->
            FilterChip(selected = save.care.plan == plan, onClick = { if (save.care.plan != plan) onChange(save.copy(care = save.care.copy(plan = plan)), "Building care plan") },
                label = { Text("${plan.label} · ${CineCredits.lakh(save.yearlyUpkeep(plan))} a year") }, modifier = Modifier.testTag("care-${plan.name}"))
        }
    }
    Text(if (save.accounts.arrears > 0) "Bills are unpaid, so buildings wear out ${CarePlan.NONE.yearlyWear}% a year."
        else "Buildings wear out about ${save.care.plan.yearlyWear}% a year.", style = MaterialTheme.typography.bodySmall)
    val worst = EmpireCampusBuilding.entries.filter { save.repairCost(it) > 0 }
    val cash = save.labCash()
    val total = worst.sumOf { save.repairCost(it).toLong() }
    if (worst.isEmpty()) Text("Every building is as good as new.", color = EmpireMint, style = MaterialTheme.typography.bodySmall)
    else {
        Button(onClick = { onChange(save.repair(worst), "Building repairs") }, enabled = cash >= total,
            modifier = Modifier.fillMaxWidth().testTag("repair-all")) { Text("Repair all · ${CineCredits.lakh(total)}") }
        worst.filter { save.care.condition(it) < GOOD_CONDITION }.forEach { building ->
            OutlinedButton(onClick = { onChange(save.repair(listOf(building)), "${building.label} repairs") }, enabled = cash >= save.repairCost(building),
                modifier = Modifier.testTag("repair-${building.name}")) {
                Text("Repair ${building.label} (${conditionLabel(save.care.condition(building))}) · ${CineCredits.lakh(save.repairCost(building))}")
            }
        }
    }
}

/** Every studio building with the rent it is holding, plus the Research Center. */
@Composable
internal fun EmpireStudioYard(save: Save, onCollect: () -> Unit, onBuilding: (EmpireCampusBuilding) -> Unit, onResearch: () -> Unit,
    onCare: (Save?, String) -> Unit) {
    val total = save.rent.total
    EmpirePanel(Modifier.fillMaxWidth(), accent = CoinGold) {
        EmpireSection("Bonus rent", "Every room and piece of equipment you own earns a bonus each game day, on top of renting it out to other studios. It keeps adding up until you collect it. Tap any coin to collect from every building.")
        EmpireCampusBuilding.entries.map { it }.plus(null).chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { building ->
                    if (building == null) {
                        val lab = save.lab
                        val waiting = lab.unlocked.size - lab.installed.size
                        YardTile("Research Center", when {
                            !lab.built -> "Not built"
                            lab.current != null -> "${(lab.readyDay - save.gameDay).coerceAtLeast(0)} days left"
                            else -> "${lab.installed.size}/${LabProject.entries.size} installed"
                        }, R.drawable.empire_asset_virtual, !lab.built, "yard-research", onResearch, Modifier.weight(1f)) {
                            if (waiting > 0) Text("$waiting ready to install", color = Color.White, style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp).clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF3B4FA0)).padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    } else {
                        val owned = building.crafts.count { save.craftAssets.value(it) > 0 }
                        val ready = save.rent.ready(building)
                        YardTile(building.label, if (owned == 0) "Nothing owned" else if (save.marketEconomy) "$owned/${building.crafts.size} crafts · ${conditionLabel(save.care.condition(building))}" else "$owned/${building.crafts.size} crafts owned", building.picture,
                            owned == 0, "yard-${building.name}", { onBuilding(building) }, Modifier.weight(1f)) {
                            if (ready > 0) RentBubble(ready, building.label,
                                Modifier.align(Alignment.TopCenter).padding(top = 8.dp).testTag("rent-${building.name}"), onCollect)
                        }
                    }
                }
            }
        }
        Button(onClick = onCollect, enabled = total > 0, modifier = Modifier.fillMaxWidth().testTag("rent-collect-all"),
            shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = RentGreen, contentColor = Color.White)) {
            Coin(Modifier.size(22.dp))
            Text(if (total > 0) "Collect all · ${CineCredits.lakh(total)}" else "No bonus rent yet",
                modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
        }
        if (save.marketEconomy && save.craftAssets.levels.isNotEmpty()) BuildingCarePanel(save, onCare)
    }
}

@Composable
internal fun EmpireResearchCenterDialog(save: Save, onChange: (Save?, String) -> Unit, onDismiss: () -> Unit) {
    fun price(amount: Int) = save.marketCost(amount, save.gameDay)
    val cash = save.labCash()
    val lab = save.lab
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Research Center") }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Unlock advanced equipment for every building. Each piece takes $ADVANCED_SAVING% off the cast, director and running costs of your films, and earns bonus rent too. With every room at the top level and everything installed, a film costs about 70% less.")
            EmpireMetric("Saved on cast, director and running costs", "${save.studioRebate}%", EmpireMint)
            LinearProgressIndicator(progress = { save.studioRebate.toFloat() / MAX_STUDIO_REBATE }, modifier = Modifier.fillMaxWidth(), color = EmpireMint)
            Text("Cash you can spend · ${CineCredits.lakh(cash)}", style = MaterialTheme.typography.bodySmall)
            if (!lab.built) {
                Button(onClick = { onChange(save.buildResearchCenter(), "Research Center built") }, enabled = cash >= price(RESEARCH_CENTER_PRICE),
                    modifier = Modifier.fillMaxWidth().testTag("research-build")) { Text("Build · ${CineCredits.lakh(price(RESEARCH_CENTER_PRICE))}") }
                return@Column
            }
            lab.current?.let { Text("Working on ${it.label} · ready ${empireCalendarDate(lab.readyDay)}", color = CoinGold) }
            EmpireCampusBuilding.entries.forEach { building ->
                HorizontalDivider()
                Text(building.title, style = MaterialTheme.typography.titleMedium)
                LabProject.entries.filter { it.building == building }.forEach { project ->
                    val block = save.researchBlock(project)
                    Text(project.label, style = MaterialTheme.typography.titleSmall)
                    when (project) {
                        in lab.installed -> if (save.workingAssets.roomsReady(project)) Text("Installed", color = EmpireMint)
                            else Text("Resting. Every room must be ${project.rooms.label} or better, not booked out, and not closed for repairs.", color = EmpireCoral)
                        in lab.unlocked -> Button(onClick = { onChange(save.installAdvanced(project), "${project.label} installed") },
                            enabled = cash >= price(project.installPrice), modifier = Modifier.testTag("install-${project.name}")) {
                            Text("Install · ${CineCredits.lakh(price(project.installPrice))}")
                        }
                        lab.current -> Text("${(lab.readyDay - save.gameDay).coerceAtLeast(0)} days left", color = CoinGold)
                        else -> if (block != null) Text(block, style = MaterialTheme.typography.bodySmall)
                            else OutlinedButton(onClick = { onChange(save.startResearch(project), "${project.label} research") },
                                enabled = cash >= price(project.researchPrice), modifier = Modifier.testTag("research-${project.name}")) {
                                Text("Research · ${CineCredits.lakh(price(project.researchPrice))} · ${project.days} days")
                            }
                    }
                }
            }
        }
    })
}
