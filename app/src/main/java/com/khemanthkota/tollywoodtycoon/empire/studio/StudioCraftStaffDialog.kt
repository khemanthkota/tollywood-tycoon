package com.khemanthkota.tollywoodtycoon.empire

import com.khemanthkota.tollywoodtycoon.content.PackArtworkPreview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun StudioCraftStaffDialog(
    price: (Int) -> Int,
    buyPrice: (Int) -> Int,
    resaleValue: (FilmCraft, CraftAssetKind) -> Int,
    condition: (EmpireCampusBuilding) -> Int,
    upkeep: Int,
    marketNews: String,
    demandNews: (FilmCraft) -> String,
    workingAssets: CraftAssets,
    staff: CraftStaff,
    availableCash: Long,
    managerSalaries: Int,
    assets: CraftAssets,
    canChange: Boolean,
    canInvest: (FilmCraft, CraftAssetKind) -> Boolean,
    onInvest: (FilmCraft, CraftAssetKind) -> Boolean,
    onSell: (FilmCraft, CraftAssetKind) -> Boolean,
    rentalOffer: (FilmCraft, CraftAssetKind) -> CraftRental?,
    onAutoRental: (FilmCraft, CraftAssetKind, Boolean) -> Boolean,
    onRent: (FilmCraft, CraftAssetKind) -> Boolean,
    gameDay: Int,
    firstFilmReserve: Int,
    onLearnCrafts: () -> Unit,
    onSave: (StaffChange) -> Boolean,
    onDismiss: () -> Unit,
    initialBuilding: EmpireCampusBuilding? = null,
    initialCraft: FilmCraft? = null,
    activeCrafts: Set<FilmCraft> = emptySet(),
) {
    var stage by remember { mutableStateOf(CraftStage.PRE_PRODUCTION) }
    var building by remember(initialBuilding) { mutableStateOf(initialBuilding) }
    var craft by remember(initialCraft) { mutableStateOf(initialCraft) }
    var expandedRole by remember(stage, building, craft) { mutableStateOf<FilmCraft?>(craft) }
    var sale by remember { mutableStateOf<Pair<FilmCraft, CraftAssetKind>?>(null) }
    var dismissRole by remember { mutableStateOf<CraftStaffRole?>(null) }
    var saveError by remember { mutableStateOf(false) }
    fun apply(change: StaffChange) { saveError = !onSave(change) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(craft?.campusLabel ?: building?.title ?: "Craft ownership and staff") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                building?.let { PackArtworkPreview("building:" + it.name, it.title) }
                val help = rememberHelpBook()
                building?.let { place -> help?.answer("building-" + place.name)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) } }
                craft?.let { EmpireFacilityModelPreview(it,assets.level(it,CraftAssetKind.FACILITY),
                    assets.level(it,CraftAssetKind.EQUIPMENT), it in activeCrafts) }
                EmpirePanel(accent = EmpireMint) {
                    Text("Craft shopping budget", style = MaterialTheme.typography.labelMedium)
                    Text("${CineCredits.lakh(availableCash)}", style = MaterialTheme.typography.headlineMedium, color = EmpireMint)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EmpireMetric("Monthly wages", "${CineCredits.lakh(staff.salaries)}", EmpireLilac, Modifier.weight(1f))
                        EmpireMetric("Yearly upkeep", "${CineCredits.lakh(upkeep)}", EmpireCoral, Modifier.weight(1f))
                    }
                    Text("${staff.specialists.size} permanent · ${staff.contractEnds.count { it.value > gameDay }} temporary specialists", style = MaterialTheme.typography.bodySmall)
                    Text("Total base staff and manager wages · ${CineCredits.lakh(staff.salaries + managerSalaries)} / month", style = MaterialTheme.typography.bodySmall)
                    if (assets.levels.isNotEmpty()) Text("Your workspaces cut each film's core running costs by ${workingAssets.operationsSaving}%.", style = MaterialTheme.typography.bodySmall)
                    if (marketNews.isNotEmpty()) Text(marketNews, style = MaterialTheme.typography.bodySmall)
                    if (firstFilmReserve > 0) {
                        Text("First film reserve · ${CineCredits.lakh(firstFilmReserve)}", style = MaterialTheme.typography.labelSmall)
                    }
                    if (canChange && availableCash == 0L && assets.liquidationValue > 0) {
                        Text("You can sell unused equipment or facilities to raise cash.")
                    }
                }
                TextButton(onClick = onLearnCrafts) { Text("Learn the 24 crafts") }
                if (craft != null || building != null) TextButton(onClick = { craft = null; building = null }) { Text("View all crafts") }
                if (craft == null) {
                EmpireInfo("What the prices cover", "Each craft starts with a different kit and workspace. A writing workstation and small room need less capital than a cinema camera or set workshop. Recruitment is a one-time hiring cost. Wages are monthly. Upkeep is quoted for a year and collected in monthly parts.")
                EmpireInfo("First movie tip", "Choose one job you will use often, like editing. Buy its tools only if you plan to use them again. You can hire other studios for the remaining jobs when you plan your movie.")
                EmpireInfo("Rent or own?", "Outside quotes in Plan film crew cover the supplier's work for one film. Compare them with the shop price, upkeep and staff pay if you plan to use a craft often. With auto-rent on, other studios book your gear in its spare hours, even while you make a film. The fee is paid to you right away, and your own films can still use the gear. You can also book it out yourself without waiting for an automatic booking, but then it is tied up until the booking ends. Everything you own also earns bonus coins to collect on the Studio screen.")

                EmpireInfo("Build your studio", "Everything you own makes films cheaper. Outside crews charge less and do better work when they use your equipment and rooms, and workspaces also cut core running costs. Your own specialists work for no film fee and gain the most from your gear. Start with the crafts you use often.")

                }
                if (!canChange) Text("Finish or cancel current films to change studio resources.")
                if (saveError) Text("Staff change could not be saved.", color = MaterialTheme.colorScheme.error)
                if (building == null && craft == null) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CraftStage.entries.forEach { group ->
                        FilterChip(selected = stage == group, onClick = { stage = group }, label = {
                            Text(group.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() })
                        })
                    }
                }
                FilmCraft.entries.filter { item -> craft?.let { item == it } ?: (building?.let { item in it.crafts } ?: (item.stage == stage)) }.forEach { item ->
                    val role = CraftStaffRole.entries.firstOrNull { it.craft == item }
                    HorizontalDivider()
                    val employed = role != null && staff.specialists[role] != null
                    val contracted = role != null && (staff.contractEnds[role] ?: 0) > gameDay
                    val ownedKinds = CraftAssetKind.entries.count { assets.level(item, it) != null }
                    if (craft == null) Text(item.campusLabel, style = MaterialTheme.typography.titleMedium)
                    Text("${if (employed) "Permanent staff" else if (contracted) "Contracted staff" else if (role == null) "External crew" else "No in-house specialist"} · $ownedKinds/${CraftAssetKind.entries.size} asset types owned",
                        color = if (employed || contracted) EmpireMint else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                    if (workingAssets.crewSaving(item) > 0) Text("Outside crews charge ${workingAssets.crewSaving(item)}% less for this craft.",
                        color = EmpireMint, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { expandedRole = if (expandedRole == item) null else item }) {
                        Text(if (expandedRole == item) "Hide equipment & staff" else "Manage equipment & staff")
                    }
                    if (expandedRole == item) {
                    if (ownedKinds > 0) {
                        Text(demandNews(item), style = MaterialTheme.typography.bodySmall)
                        Text("Building condition: ${condition(item.campusBuilding)}%", style = MaterialTheme.typography.bodySmall,
                            color = if (condition(item.campusBuilding) < GOOD_CONDITION) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    CraftAssetKind.entries.forEach { kind ->
                        val level = assets.level(item, kind)
                        val next = CraftCapability.entries.getOrNull((level?.ordinal ?: -1) + 1)
                        Text("${kind.label} · ${level?.label ?: "Unowned"}", style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(progress = { ((level?.ordinal ?: -1) + 1).toFloat() / CraftCapability.entries.size },
                            modifier = Modifier.fillMaxWidth(), color = EmpireMint)
                        Text(kind.description(item), style = MaterialTheme.typography.bodySmall)
                        val booking = assets.rental(item, kind, gameDay)
                        if (booking != null) {
                            Text("Rented to ${booking.renter} until ${empireCalendarDate(booking.untilDay)}.")
                        }
                        val offer = rentalOffer(item, kind)
                        if (offer != null) {
                            EmpireGameplayAction(
                                "Rent to ${offer.renter} · ${CineCredits.lakh(offer.fee)}",
                                "Collect the rent now. Until ${empireCalendarDate(offer.untilDay)} your films cannot use this craft's gear and get no discount from it. You still pay upkeep.",
                                onClick = { saveError = !onRent(item, kind) },
                            )
                        }
                        if (level != null) {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.material3.Switch(
                                    checked = assets.autoRentalEnabled(item, kind),
                                    onCheckedChange = { saveError = !onAutoRental(item, kind, it) })
                                Text("Auto-rent ${kind.label.lowercase()}")
                            }
                            EmpireGameplayAction(
                                "Sell ${kind.label.lowercase()} · ${CineCredits.lakh(resaleValue(item, kind))}",
                                "Gives you cash and removes this asset’s upkeep, crew discount and craft quality bonus. Your employees keep their jobs.",
                                enabled = canChange && booking == null,
                                onClick = { sale = item to kind },
                            )
                        }
                        if (next != null) {
                            val cost = buyPrice(kind.investment(item, next))
                            val extraUpkeep = kind.upkeep(next) - (level?.let(kind::upkeep) ?: 0)
                            EmpireGameplayAction(
                                "${if (level == null) "Buy" else "Upgrade to"} ${next.label} ${kind.label.lowercase()} · ${CineCredits.lakh(cost)}",
                                "Takes another ${kind.crewSaving(next) - (level?.let(kind::crewSaving) ?: 0)}% off outside crew fees for this craft and improves the work.${if (kind == CraftAssetKind.FACILITY) " Also helps cut core running costs." else ""} ${if (extraUpkeep > 0) "Adds ${CineCredits.lakh(price(extraUpkeep))} in yearly upkeep." else "No upkeep at this level."} Your first studio asset may also start a 1K CC monthly utility bill.",
                                enabled = canInvest(item, kind),
                                onClick = { saveError = !onInvest(item, kind) },
                            )
                        }
                    }
                    if (role != null) {
                    Text(role.purpose, style = MaterialTheme.typography.bodySmall)
                    val specialist = staff.specialists[role]
                    if (specialist == null) {
                        Text("${CineCredits.lakh(role.salary)} per month")
                        val hire = staff.recruit(role, availableCash, managerSalaries, gameDay)
                        TextButton(enabled = canChange && hire != null, onClick = { hire?.let(::apply) }) {
                            Text("Recruit · ${CineCredits.lakh(role.hiringCost)}")
                        }
                        val end = staff.contractEnds[role]?.takeIf { gameDay < it }
                        if (end != null) Text("Contract ends ${empireCalendarDate(end)}")
                        else {
                            val agreement = staff.contract(role, gameDay, availableCash)
                            EmpireGameplayAction(
                                "Contract for $CRAFT_CONTRACT_DAYS days · ${CineCredits.lakh(role.salary * 5)}",
                                "Pay once for a temporary specialist. They can cover planned work before the end date, with no monthly salary or film rental charge.",
                                enabled = canChange && agreement != null,
                                onClick = { agreement?.let(::apply) },
                            )
                        }
                    } else {
                        Text("Skill ${specialist.skill} · Films ${specialist.filmCredits} · ${CineCredits.lakh(role.salary)}/month")
                        Row {
                            val training = staff.train(role, availableCash)
                            TextButton(enabled = canChange && training != null, onClick = { training?.let(::apply) }) {
                                Text("Train · ${CineCredits.lakh(role.trainingCost)}")
                            }
                            TextButton(enabled = canChange, onClick = { dismissRole = role }) { Text("Dismiss") }
                        }
                    }
                    }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
    dismissRole?.let { role ->
        if (staff.specialists[role] != null) AlertDialog(
            onDismissRequest = { dismissRole = null },
            title = { Text("Dismiss ${role.label}?") },
            text = { Text("The specialist leaves and their skill and film experience are lost. Base monthly wages decrease by ${CineCredits.lakh(role.salary)}.") },
            confirmButton = { TextButton(enabled = canChange, onClick = { dismissRole = null; apply(staff.dismiss(role)) }) { Text("Confirm dismissal") } },
            dismissButton = { TextButton(onClick = { dismissRole = null }) { Text("Cancel") } },
        )
    }
    sale?.let { (role, kind) ->
        val level = assets.level(role, kind)
        if (level != null) AlertDialog(
            onDismissRequest = { sale = null },
            title = { Text("Sell ${kind.label.lowercase()}?") },
            text = { Text("The studio receives ${CineCredits.lakh(resaleValue(role, kind))} and loses this asset's craft bonus and crew discount.") },
            confirmButton = { TextButton(onClick = { sale = null; saveError = !onSell(role, kind) }) { Text("Sell asset") } },
            dismissButton = { TextButton(onClick = { sale = null }) { Text("Cancel") } },
        )
    }
}

internal val CraftStaffRole.purpose: String get() = when (this) {
    CraftStaffRole.WRITING -> "Turns a story into scenes and dialogue."
    CraftStaffRole.CAMERA -> "Plans how the pictures look."
    CraftStaffRole.POSTPRODUCTION -> "Puts scenes in order and keeps the story moving."
    CraftStaffRole.MARKETING -> "Tells people about the movie."
    CraftStaffRole.DIRECTION -> "Guides the team as it tells the story."
    CraftStaffRole.ACTING -> "Brings characters to life."
    CraftStaffRole.CAMERA_OPERATIONS -> "Runs the camera and keeps shots steady."
    CraftStaffRole.LIGHTING -> "Helps people see what matters in a scene."
    CraftStaffRole.ART_DIRECTION -> "Designs the world where the story happens."
    CraftStaffRole.SET_CONSTRUCTION -> "Builds places the actors can use."
    CraftStaffRole.MAKEUP -> "Helps faces look right for each scene."
    CraftStaffRole.COSTUMES -> "Chooses clothes that fit the characters."
    CraftStaffRole.HAIR_STYLING -> "Styles hair to match each character."
    CraftStaffRole.STUNTS -> "Helps the team film risky-looking action safely."
    CraftStaffRole.CHOREOGRAPHY -> "Plans dances and shared movements."
    CraftStaffRole.MUSIC -> "Uses music to help viewers feel the story."
    CraftStaffRole.SINGING -> "Records voices for songs."
    CraftStaffRole.SOUND_RECORDING -> "Records clear voices and sounds on set."
    CraftStaffRole.DUBBING -> "Records dialogue after filming."
    CraftStaffRole.VISUAL_EFFECTS -> "Adds or changes pictures on a computer."
    CraftStaffRole.PRACTICAL_EFFECTS -> "Makes effects like rain or smoke on set."
    CraftStaffRole.COLOR_GRADING -> "Adjusts colors so the scenes look right together."
    CraftStaffRole.PRODUCTION_MANAGEMENT -> "Organizes the people, money, and schedule."
    CraftStaffRole.TRANSPORTATION -> "Gets people and tools to filming locations."
}
