package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
    staff: CraftStaff,
    availableCash: Long,
    managerSalaries: Int,
    assets: CraftAssets,
    canChange: Boolean,
    onInvest: (FilmCraft, CraftAssetKind) -> Boolean,
    onSell: (FilmCraft, CraftAssetKind) -> Boolean,
    rentalOffer: (FilmCraft, CraftAssetKind) -> CraftRental?,
    onRent: (FilmCraft, CraftAssetKind) -> Boolean,
    gameDay: Int,
    firstFilmReserve: Int,
    onLearnCrafts: () -> Unit,
    onSave: (StaffChange) -> Boolean,
    onDismiss: () -> Unit
) {
    var stage by remember { mutableStateOf(CraftStage.PRE_PRODUCTION) }
    var sale by remember { mutableStateOf<Pair<FilmCraft, CraftAssetKind>?>(null) }
    var saveError by remember { mutableStateOf(false) }
    fun apply(change: StaffChange) { saveError = !onSave(change) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Craft ownership and staff") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (firstFilmReserve > 0) {
                    EmpirePanel(accent = EmpireMint) {
                        Text("Craft shopping budget · ₹${availableCash}L", style = MaterialTheme.typography.titleSmall)
                        Text("Keep ₹${firstFilmReserve}L for your first film, after upcoming studio bills. You can hire outside crews for crafts you don’t own.")
                        if (availableCash == 0L) {
                            Text("You can sell unused equipment or facilities to raise cash.")
                        }
                    }
                }
                TextButton(onClick = onLearnCrafts) { Text("Learn the 24 crafts") }
                EmpireInfo("Buy, rent, hire or upgrade", "🧰 Buy a camera to keep it. 📅 Rent a camera to use it for a while. 👤 Hire someone to run it. ⬆️ Upgrade a camera you own to improve your shots.")
                EmpireInfo("First movie tip", "Choose one job you will use often, like editing. Buy its tools only if you plan to use them again. You can hire other studios for the remaining jobs when you plan your movie.")
                EmpireInfo("Rent or own?", "Outside quotes change with the length and needs of your movie and which crews are free. Compare a quote in Plan film crew with the shop price plus monthly care and staff pay. Renting out your own gear pays you, but ties it up for 30 days.")
                Text("₹${staff.salaries}L monthly wages · +${staff.potentialQualityBonus} potential quality when assigned")
                Text("Equipment and facilities cost ₹${assets.upkeep}L each month · ₹${assets.upkeep * 12}L each year.")
                EmpireInfo("Build your studio", "Hire people for the jobs you use often. Buy tools and workspaces to help them do better work. Start with a few crafts and pay other studios for the rest.")
                Text("Specialists gain experience on each completed film. Wages come from studio payroll.")
                if (!canChange) Text("Finish or cancel current films to change studio resources.")
                if (saveError) Text("Staff change could not be saved.", color = MaterialTheme.colorScheme.error)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CraftStage.entries.forEach { group ->
                        FilterChip(selected = stage == group, onClick = { stage = group }, label = {
                            Text(group.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() })
                        })
                    }
                }
                CraftStaffRole.entries.filter { it.craft.stage == stage }.forEach { role ->
                    HorizontalDivider()
                    Text(role.label, style = MaterialTheme.typography.titleSmall)
                    CraftAssetKind.entries.forEach { kind ->
                        val level = assets.level(role.craft, kind)
                        val next = CraftCapability.entries.getOrNull((level?.ordinal ?: -1) + 1)
                        Text("${kind.label} · ${level?.label ?: "Unowned"}")
                        val booking = assets.rental(role.craft, kind, gameDay)
                        if (booking != null) {
                            Text("Rented to ${booking.renter} until ${empireCalendarDate(booking.untilDay)}.")
                        }
                        val offer = rentalOffer(role.craft, kind)
                        if (offer != null) {
                            EmpireGameplayAction(
                                "Rent to ${offer.renter} · ₹${offer.fee}L",
                                "Collect the rent now. The craft is unavailable in-house for 30 days. You still pay monthly upkeep.",
                                onClick = { saveError = !onRent(role.craft, kind) },
                            )
                        }
                        if (level != null) {
                            EmpireGameplayAction(
                                "Sell ${kind.label.lowercase()} · ₹${kind.resale(role.craft, level)}L",
                                "Gives you cash and removes this asset’s upkeep and craft quality bonus. Your employees keep their jobs.",
                                enabled = canChange && booking == null,
                                onClick = { sale = role.craft to kind },
                            )
                        }
                        if (next != null) {
                            val price = kind.investment(role.craft, next)
                            val extraUpkeep = kind.upkeep(next) - (level?.let(kind::upkeep) ?: 0)
                            EmpireGameplayAction(
                                "${if (level == null) "Buy" else "Upgrade to"} ${next.label} ${kind.label.lowercase()} · ₹${price}L",
                                "Adds ₹${extraUpkeep}L each month (₹${extraUpkeep * 12}L a year). Helps your own staff make better work. Each purchased level gives one more craft quality point.",
                                enabled = canChange && booking == null && availableCash >= price + extraUpkeep,
                                onClick = { saveError = !onInvest(role.craft, kind) },
                            )
                        }
                    }
                    Text(role.purpose, style = MaterialTheme.typography.bodySmall)
                    val specialist = staff.specialists[role]
                    if (specialist == null) {
                        Text("₹${role.salary}L per month")
                        val hire = staff.recruit(role, availableCash, managerSalaries, gameDay)
                        TextButton(enabled = canChange && hire != null, onClick = { hire?.let(::apply) }) {
                            Text("Recruit · ₹${role.hiringCost}L")
                        }
                        val end = staff.contractEnds[role]?.takeIf { gameDay < it }
                        if (end != null) Text("Contract ends ${empireCalendarDate(end)}")
                        else {
                            val agreement = staff.contract(role, gameDay, availableCash)
                            EmpireGameplayAction(
                                "Contract for $CRAFT_CONTRACT_DAYS days · ₹${role.salary * 5}L",
                                "Pay once for a temporary specialist. They can cover planned work before the end date, with no monthly salary or film rental charge.",
                                enabled = canChange && agreement != null,
                                onClick = { agreement?.let(::apply) },
                            )
                        }
                    } else {
                        Text("Skill ${specialist.skill} · Films ${specialist.filmCredits} · ₹${role.salary}L/month")
                        Row {
                            val training = staff.train(role, availableCash)
                            TextButton(enabled = canChange && training != null, onClick = { training?.let(::apply) }) {
                                Text("Train · ₹${role.trainingCost}L")
                            }
                            TextButton(enabled = canChange, onClick = { apply(staff.dismiss(role)) }) { Text("Dismiss") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
    sale?.let { (role, kind) ->
        val level = assets.level(role, kind)
        if (level != null) AlertDialog(
            onDismissRequest = { sale = null },
            title = { Text("Sell ${kind.label.lowercase()}?") },
            text = { Text("The studio receives ₹${kind.resale(role, level)}L and loses this asset's craft bonus.") },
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
