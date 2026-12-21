package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Passwords are transient UI state, never persisted with rememberSaveable or logs. */
@Composable
internal fun CareerBackupDialog(storage: EmpireCareerSlots, slot: CareerSlot?,
                                protectAfterBackup: Boolean = false,
                                onDismiss: () -> Unit, onSuccess: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val exporting = slot != null
    val supported = remember { CareerBackupCipher.isAvailable() }
    fun clear() { password = ""; confirm = "" }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val chosen = slot
        if (uri == null || chosen == null) { busy = false; clear() }
        else {
            val secret = password.toCharArray()
            clear()
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val backup = storage.exportBackup(chosen.id, secret)
                        try {
                            CareerBackupTransfer.writeAndVerify(backup,
                                openOutput = { requireNotNull(context.contentResolver.openOutputStream(uri, "w")) },
                                openInput = { requireNotNull(context.contentResolver.openInputStream(uri)) }
                            ) { written ->
                                if (protectAfterBackup) {
                                    check(storage.protectWithBackup(chosen.id, written, secret)) { "Career changed or protection could not be committed." }
                                }
                            }
                        } finally { backup.fill(0) }
                    }
                    onSuccess(if (protectAfterBackup) "Local career encrypted. Keep your verified backup and passphrase separately."
                        else "Encrypted backup exported. Keep the file and passphrase safe.")
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) {
                    message = if (protectAfterBackup) "Could not confirm protection. Keep any backup created. Close and check career status, or try another location."
                        else "Could not verify the exported backup. No career was changed. Try another save location."
                }
                finally { secret.fill('\u0000'); busy = false }
            }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) { busy = false; clear() }
        else {
            val secret = password.toCharArray()
            clear()
            scope.launch {
                try {
                    val restored = withContext(Dispatchers.IO) {
                        val backup = requireNotNull(context.contentResolver.openInputStream(uri)).use { input -> CareerPortableBackup.readBounded(input) }
                        try { requireNotNull(storage.restoreBackup(backup, secret)) }
                        finally { backup.fill(0) }
                    }
                    onSuccess("Restored ${restored.name} as a separate career.")
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = "Could not restore. Check the backup and passphrase; existing careers are unchanged." }
                finally { secret.fill('\u0000'); busy = false }
            }
        }
    }
    val valid = supported && password.length in CareerBackupCipher.MIN_PASSWORD..CareerBackupCipher.MAX_PASSWORD &&
        (!exporting || password == confirm)
    AlertDialog(
        onDismissRequest = { if (!busy) { clear(); onDismiss() } },
        title = { Text(if (protectAfterBackup) "Protect local career" else if (exporting) "Export career backup" else "Restore career backup") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (protectAfterBackup) "First save a password-encrypted recovery file. Only after verifying that file will this phone's career be encrypted. Keep the backup outside the app and export fresh backups as you play. Uninstalling or changing phones can lose the device key."
                    else if (exporting) "Use a passphrase of at least 12 characters. Keep it separately; it cannot be recovered."
                    else "Enter the original backup passphrase. The restored studio will be a new career, not a replacement.")
                if (protectAfterBackup) Text("Choose a passphrase of at least 12 characters. It cannot be recovered.")
                OutlinedTextField(password, { password = it.take(CareerBackupCipher.MAX_PASSWORD) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Passphrase") }, enabled = !busy,
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (exporting) OutlinedTextField(confirm, { confirm = it.take(CareerBackupCipher.MAX_PASSWORD) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Confirm passphrase") }, enabled = !busy,
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (!supported) Text("Encrypted backup is unavailable on this device because its encryption provider is unsupported.", color = MaterialTheme.colorScheme.error)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(enabled = valid && !busy, onClick = {
                busy = true; message = ""
                try {
                    if (exporting) create.launch("cinema-career.cebackup")
                    else open.launch(arrayOf("*/*"))
                } catch (_: Exception) { busy = false; clear(); message = "Could not open the document picker." }
            }) { Text(if (protectAfterBackup) "Back up and protect" else if (exporting) "Choose save location" else "Choose backup file") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = { clear(); onDismiss() }) { Text("Cancel") } }
    )
}
