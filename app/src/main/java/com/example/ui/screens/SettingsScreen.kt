package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ShopSettingsEntity
import com.example.ui.components.FintechCard
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RoseDanger
import com.example.util.BengaliFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    shopSettings: ShopSettingsEntity,
    onSaveSettings: (String, String, String, String, String?) -> Unit,
    onGenerateBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onClearDemoData: () -> Unit,
    onRestoreDemoData: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var shopName by remember { mutableStateOf(shopSettings.shopName) }
    var slogan by remember { mutableStateOf(shopSettings.slogan) }
    var phone by remember { mutableStateOf(shopSettings.phone) }
    var address by remember { mutableStateOf(shopSettings.address) }
    var logoBase64 by remember { mutableStateOf(shopSettings.logoBase64) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(shopSettings) {
        shopName = shopSettings.shopName
        slogan = shopSettings.slogan
        phone = shopSettings.phone
        address = shopSettings.address
        logoBase64 = shopSettings.logoBase64
    }

    // Zero-permission Android Photo Picker for Shop Logo upload
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    BengaliFormatters.encodeUriToBase64Logo(context, uri)
                }
                if (encoded != null) {
                    logoBase64 = encoded
                    onSaveSettings(shopName, slogan, phone, address, encoded)
                    onToast("দোকানের লোগো আপডেট হয়েছে!")
                } else {
                    onToast("লোগো প্রক্রিয়া করতে সমস্যা হয়েছে")
                }
            }
        }
    }

    // Zero-permission Storage Access Framework JSON Backup Export
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onGenerateBackupJson()
                val written = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }.getOrDefault(false)
                }
                if (written) {
                    onToast("JSON ব্যাকআপ ফাইল সফলভাবে সংরক্ষণ হয়েছে!")
                } else {
                    onToast("ব্যাকআপ সংরক্ষণ করা যায়নি")
                }
            }
        }
    }

    // Zero-permission Storage Access Framework JSON Backup Restore
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                    }.getOrNull()
                }
                if (!content.isNullOrBlank()) {
                    onImportBackupJson(content)
                } else {
                    onToast("ব্যাকআপ ফাইলটি পড়া যায়নি")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_header") {
            Column {
                Text(
                    text = "সেটিংস ও ব্যাকআপ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "দোকানের তথ্য, লোগো এবং JSON ডেটা ব্যাকআপ পরিচালনা করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Shop Info & Logo Card
        item(key = "shop_info_card") {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "দোকানের তথ্য (ইনভয়েসে প্রদর্শিত হবে)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Logo Upload Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ShopLogoAvatar(logoBase64 = logoBase64, size = 66.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary),
                                modifier = Modifier.testTag("upload_logo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "লোগো আপলোড",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("দোকানের লোগো আপলোড", color = EmeraldPrimary)
                            }
                            if (!logoBase64.isNullOrBlank()) {
                                TextButton(
                                    onClick = {
                                        logoBase64 = null
                                        onSaveSettings(shopName, slogan, phone, address, null)
                                        onToast("ডিফল্ট লোগো ফিরিয়ে আনা হয়েছে")
                                    }
                                ) {
                                    Text("ডিফল্ট লোগো ব্যবহার করুন", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it },
                        label = { Text("দোকানের নাম") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_name_input")
                    )
                    OutlinedTextField(
                        value = slogan,
                        onValueChange = { slogan = it },
                        label = { Text("দোকানের স্লোগান") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_slogan_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("মোবাইল নম্বর") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_phone_input")
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("ঠিকানা") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_address_input")
                    )

                    Button(
                        onClick = {
                            onSaveSettings(shopName, slogan, phone, address, logoBase64)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "সেভ করুন",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("দোকানের তথ্য সেভ করুন")
                    }
                }
            }
        }

        // JSON Backup & Restore Card
        item(key = "backup_card") {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "ডেটা ব্যাকআপ ও রিস্টোর (JSON)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "আপনার সব অর্ডার, আয়-খরচ, বাকি খাতা ও দোকানের সেটিংস নিরাপদ .json ফাইল হিসেবে সংরক্ষণ বা রিস্টোর করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            exportJsonLauncher.launch("smart_hisab_backup.json")
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_json_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = "ব্যাকআপ ডাউনলোড",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("JSON ব্যাকআপ ডাউনলোড করুন")
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onGenerateBackupJson()
                                val shared = withContext(Dispatchers.IO) {
                                    com.example.util.InvoiceImageExporter.shareBackupJsonFile(context, json)
                                }
                                if (!shared) {
                                    onToast("ব্যাকআপ শেয়ার করা যায়নি")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_json_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "ব্যাকআপ শেয়ার করুন",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ব্যাকআপ ফাইল সরাসরি শেয়ার করুন", color = EmeraldPrimary)
                    }

                    OutlinedButton(
                        onClick = {
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_json_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "ব্যাকআপ রিস্টোর",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ব্যাকআপ ফাইল থেকে রিস্টোর করুন", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Native Android Offline Status Card
        item(key = "app_offline_status_card") {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = com.example.ui.theme.EmeraldSoftBg,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OfflinePin,
                        contentDescription = "অফলাইন সাপোর্ট",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "অ্যান্ড্রয়েড নেটিভ অ্যাপ • ১০০% অফলাইন",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = com.example.ui.theme.EmeraldDeep
                        )
                        Text(
                            text = "ইন্টারনেট ছাড়াই সব হিসাব, অর্ডার ও ইনভয়েস আপনার ফোনেই নিরাপদে সংরক্ষিত থাকে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Demo Data Management Card
        item(key = "demo_data_card") {
            FintechCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ডেমো ডেটা ম্যানেজমেন্ট",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "আপনার আসল ব্যবসার হিসাব শুরু করতে চাইলে নমুনা ডেমো ডেটা এক ক্লিকে মুছে ফেলতে পারবেন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RoseDanger),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_demo_data_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = "ডেমো ডেটা মুছুন",
                            tint = RoseDanger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ডেমো ডেটা রিসেট/মুছুন", color = RoseDanger)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    TextButton(
                        onClick = onRestoreDemoData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_demo_data_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = "ডেমো ডেটা লোড করুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "নমুনা ডেমো ডেটা আবার লোড করুন",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("সব ডেটা মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text("এতে আপনার সব অর্ডার, খরচ ও বাকি খাতার এন্ট্রি মুছে যাবে। দোকানের নাম ও লোগো অক্ষত থাকবে। আপনি কি নিশ্চিত?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearDemoData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) {
                    Text("হ্যাঁ, সব মুছুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearConfirm = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
