package com.chitmanager.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                ChitManagerApp()
            }
        }
    }
}

fun uriToCompressedBase64(context: Context, uri: Uri): String {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return ""
        val original = BitmapFactory.decodeStream(inputStream)
        inputStream.close()
        if (original == null) return ""

        val maxDim = 900
        val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val newW = (original.width * scale).toInt().coerceAtLeast(1)
        val newH = (original.height * scale).toInt().coerceAtLeast(1)
        val resized = Bitmap.createScaledBitmap(original, newW, newH, true)

        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 70, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        ""
    }
}

fun base64ToBitmap(base64Str: String): Bitmap? {
    return try {
        if (base64Str.isBlank()) null
        else {
            val bytes = Base64.decode(base64Str, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    } catch (e: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> AppDropdownBox(
    label: String,
    items: List<T>,
    selectedItem: T?,
    itemText: (T) -> String,
    onItemSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedItem?.let { itemText(it) } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(itemText(item)) },
                    onClick = {
                        onItemSelected(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChitManagerApp() {
    val repo = remember { ChitRepository() }
    val members by repo.getMembersFlow().collectAsState(initial = emptyList())
    val chits by repo.getChitsFlow().collectAsState(initial = emptyList())
    val collections by repo.getCollectionsFlow().collectAsState(initial = emptyList())
    val auctions by repo.getAuctionsFlow().collectAsState(initial = emptyList())

    var isTamil by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = if (isTamil) {
        listOf("முகப்பு", "உறுப்பினர்", "சீட்டு", "வசூல்", "ஏலம்", "அறிக்கை")
    } else {
        listOf("Home", "Members", "Chits", "Collect", "Auction", "Reports")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isTamil) "சீட்டு மேலாளர்" else "CHIT MANAGER", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = { isTamil = !isTamil }) {
                        Text(if (isTamil) "English" else "தமிழ்", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Text("${index + 1}", fontWeight = FontWeight.Bold) },
                        label = { Text(title, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> DashboardScreen(isTamil, chits, members, collections)
                1 -> MembersScreen(isTamil, members, repo)
                2 -> ChitsScreen(isTamil, chits, members, repo)
                3 -> CollectionScreen(isTamil, chits, members, collections, repo)
                4 -> AuctionScreen(isTamil, chits, members, auctions) { repo.addAuction(it) }
                5 -> ReportsScreen(isTamil, chits, collections, auctions)
            }
        }
    }
}

@Composable
fun DashboardScreen(isTamil: Boolean, chits: List<ChitGroup>, members: List<Member>, collections: List<CollectionEntry>) {
    val today = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date()) }
    val totalChitAmt = chits.sumOf { it.chitValue }
    val todayCollection = collections.filter { it.date == today }.sumOf { it.amount }
    val expectedMonthly = chits.sumOf { it.chitValue }
    val collectedAll = collections.sumOf { it.amount }
    val pending = (expectedMonthly - collectedAll).coerceAtLeast(0.0)

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard(if (isTamil) "மொத்த சீட்டு மதிப்பு" else "Total Chit Amount", "₹${totalChitAmt.toInt()}")
        StatCard(if (isTamil) "இன்றைய வசூல் ($today)" else "Today's Collection ($today)", "₹${todayCollection.toInt()}")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) { StatCard(if (isTamil) "நடப்பு சீட்டுகள்" else "Active Chits", "${chits.size}") }
            Box(Modifier.weight(1f)) { StatCard(if (isTamil) "உறுப்பினர்கள்" else "Total Members", "${members.size}") }
        }
        StatCard(if (isTamil) "நிலுவைத் தொகை" else "Pending Amount", "₹${pending.toInt()}")
    }
}

@Composable
fun StatCard(label: String, value: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MembersScreen(isTamil: Boolean, members: List<Member>, repo: ChitRepository) {
    val context = LocalContext.current
    var editingMemberId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var idProof by remember { mutableStateOf("") }
    var aadhaarBase64 by remember { mutableStateOf("") }
    var referredBy by remember { mutableStateOf("") }

    var viewingAadhaarMember by remember { mutableStateOf<Member?>(null) }

    if (viewingAadhaarMember != null) {
        val target = viewingAadhaarMember!!
        val bmp = remember(target.aadhaarImageBase64) { base64ToBitmap(target.aadhaarImageBase64) }
        AlertDialog(
            onDismissRequest = { viewingAadhaarMember = null },
            title = { Text("${target.name} - Aadhaar Card", fontWeight = FontWeight.Bold) },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Aadhaar Card",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(if (isTamil) "படம் திறக்க முடியவில்லை" else "Unable to load image")
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingAadhaarMember = null }) {
                    Text(if (isTamil) "மூடு" else "Close")
                }
            }
        )
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val encoded = uriToCompressedBase64(context, uri)
            if (encoded.isNotBlank()) {
                aadhaarBase64 = encoded
                Toast.makeText(context, "Aadhaar Card Attached ✓", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Please select an image file (JPG/PNG)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun extractContact(uri: Uri) {
        try {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    if (numIdx >= 0) {
                        phone = it.getString(numIdx)?.replace("\\s+".toRegex(), "") ?: ""
                    }
                    if (name.isBlank() && nameIdx >= 0) {
                        name = it.getString(nameIdx) ?: ""
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to read contact", Toast.LENGTH_SHORT).show()
        }
    }

    val phonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            try {
                if (uri.toString().contains("phones")) {
                    extractContact(uri)
                } else {
                    val cursor = context.contentResolver.query(uri, null, null, null, null)
                    cursor?.use {
                        if (it.moveToFirst()) {
                            val idIdx = it.getColumnIndex(ContactsContract.Contacts._ID)
                            val nameIdx = it.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                            val contactId = if (idIdx >= 0) it.getString(idIdx) else ""
                            if (name.isBlank() && nameIdx >= 0) {
                                name = it.getString(nameIdx) ?: ""
                            }
                            if (contactId.isNotBlank()) {
                                val pCursor = context.contentResolver.query(
                                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                    null,
                                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                    arrayOf(contactId),
                                    null
                                )
                                pCursor?.use { pc ->
                                    if (pc.moveToFirst()) {
                                        val nIdx = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                        if (nIdx >= 0) {
                                            phone = pc.getString(nIdx)?.replace("\\s+".toRegex(), "") ?: ""
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Allow Contacts permission in Settings", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            phonePickerLauncher.launch(null)
        } else {
            Toast.makeText(context, "Contacts permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            if (editingMemberId != null) {
                Text(
                    text = if (isTamil) "உறுப்பினர் விவரத்தைத் திருத்துகிறீர்கள் (Edit Mode)" else "Editing Member Details",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (isTamil) "1. பெயர் (Name) *" else "1. Name *") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isTamil) "2. காண்டாக்ட் நம்பர்" else "2. Contact Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            phonePickerLauncher.launch(null)
                        } else {
                            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text("Phonebook")
                }
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(if (isTamil) "3. முகவரி (Address)" else "3. Address") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = idProof,
                onValueChange = { idProof = it },
                label = { Text(if (isTamil) "4. ஐடி நம்பர் (Aadhaar / ID No - Optional)" else "4. ID Number (Optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (aadhaarBase64.isBlank()) (if (isTamil) "Aadhaar Card அப்லோட் (Optional)" else "Upload Aadhaar Card (Optional)")
                        else (if (isTamil) "Aadhaar இணைக்கப்பட்டது ✓ (மாற்று)" else "Aadhaar Attached ✓ (Change)")
                    )
                }
                if (aadhaarBase64.isNotBlank()) {
                    TextButton(onClick = { aadhaarBase64 = "" }) {
                        Text(if (isTamil) "நீக்கு" else "Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            OutlinedTextField(
                value = referredBy,
                onValueChange = { referredBy = it },
                label = { Text(if (isTamil) "5. ரெஃபர் செய்தவர் (Referred By)" else "5. Referred By") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            if (editingMemberId == null) {
                                repo.addMember(
                                    Member(
                                        name = name.trim(),
                                        phone = phone.trim(),
                                        address = address.trim(),
                                        idProof = idProof.trim(),
                                        aadhaarImageBase64 = aadhaarBase64,
                                        referredBy = referredBy.trim()
                                    )
                                )
                            } else {
                                repo.updateMember(
                                    Member(
                                        id = editingMemberId!!,
                                        name = name.trim(),
                                        phone = phone.trim(),
                                        address = address.trim(),
                                        idProof = idProof.trim(),
                                        aadhaarImageBase64 = aadhaarBase64,
                                        referredBy = referredBy.trim()
                                    )
                                )
                                editingMemberId = null
                            }
                            name = ""; phone = ""; address = ""; idProof = ""; aadhaarBase64 = ""; referredBy = ""
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (editingMemberId == null) (if (isTamil) "உறுப்பினரைச் சேர்" else "Save Member")
                        else (if (isTamil) "மாற்றங்களைச் சேமி" else "Update Member")
                    )
                }

                if (editingMemberId != null) {
                    OutlinedButton(onClick = {
                        editingMemberId = null
                        name = ""; phone = ""; address = ""; idProof = ""; aadhaarBase64 = ""; referredBy = ""
                    }) {
                        Text(if (isTamil) "ரத்து" else "Cancel")
                    }
                }
            }
        }

        items(members) { m ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(m.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = {
                                editingMemberId = m.id
                                name = m.name
                                phone = m.phone
                                address = m.address
                                idProof = m.idProof
                                aadhaarBase64 = m.aadhaarImageBase64
                                referredBy = m.referredBy
                            }) {
                                Text(if (isTamil) "திருத்து" else "Edit")
                            }
                            TextButton(onClick = { repo.deleteMember(m.id) }) {
                                Text(if (isTamil) "நீக்கு" else "Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    if (m.phone.isNotBlank()) Text("Contact: ${m.phone}")
                    if (m.address.isNotBlank()) Text("Address: ${m.address}", style = MaterialTheme.typography.bodySmall)
                    if (m.idProof.isNotBlank()) Text("ID No: ${m.idProof}", style = MaterialTheme.typography.bodySmall)
                    if (m.referredBy.isNotBlank()) Text("Referred By: ${m.referredBy}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    if (m.aadhaarImageBase64.isNotBlank()) {
                        TextButton(onClick = { viewingAadhaarMember = m }) {
                            Text(if (isTamil) "Aadhaar Card பார் (View Aadhaar)" else "View Aadhaar Card")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChitsScreen(isTamil: Boolean, chits: List<ChitGroup>, members: List<Member>, repo: ChitRepository) {
    val todayDefault = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date()) }
    var name by remember { mutableStateOf("") }
    var groupCode by remember { mutableStateOf("Group A") }
    var startDate by remember { mutableStateOf(todayDefault) }
    var amount by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var comm by remember { mutableStateOf("5") }
    var managingChitId by remember { mutableStateOf<String?>(null) }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedTextField(
                value = startDate,
                onValueChange = { startDate = it },
                label = { Text(if (isTamil) "தொடங்கும் தேதி (dd-MM-yyyy)" else "Start Date (dd-MM-yyyy)") },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = if (isTamil) "குழுவைத் தேர்ந்தெடு (Group):" else "Select Group:",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Group A", "Group B", "Group C", "Group D", "Group E").forEach { grp ->
                    FilterChip(
                        selected = groupCode == grp,
                        onClick = { groupCode = grp },
                        label = { Text(grp) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (isTamil) "சீட்டு பெயர் (விருப்பம்)" else "Chit Title (Optional, e.g., 1 Lakh Chit)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text(if (isTamil) "சீட்டு தொகை (₹)" else "Chit Value (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = count,
                onValueChange = { count = it },
                label = { Text(if (isTamil) "உறுப்பினர் எண்ணிக்கை / மாதங்கள்" else "Members / Duration (Months)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = comm,
                onValueChange = { comm = it },
                label = { Text(if (isTamil) "கமிஷன் %" else "Commission %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val v = amount.toDoubleOrNull() ?: 0.0
                    val c = count.toIntOrNull() ?: 0
                    val cm = comm.toDoubleOrNull() ?: 5.0
                    if (v > 0 && c > 0) {
                        val finalTitle = name.ifBlank { "₹${v.toInt()} Chit" }
                        repo.addChitGroup(
                            ChitGroup(
                                name = finalTitle,
                                groupCode = groupCode,
                                startDate = startDate,
                                chitValue = v,
                                memberCount = c,
                                durationMonths = c,
                                commissionPercent = cm
                            )
                        )
                        name = ""; amount = ""; count = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(if (isTamil) "புதிய சீட்டு உருவாக்கு ($groupCode)" else "Create Chit ($groupCode)")
            }
        }

        items(chits) { c ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(c.displayTitle, fontWeight = FontWeight.Bold)
                    Text("Value: ₹${c.chitValue.toInt()} | Monthly: ₹${c.monthlyInstallment.toInt()} | Joined: ${c.memberIds.size}/${c.memberCount}")

                    TextButton(onClick = {
                        managingChitId = if (managingChitId == c.id) null else c.id
                    }) {
                        Text(if (isTamil) "உறுப்பினர்களை இணை / நீக்கு (${c.groupCode})" else "Manage Members for ${c.groupCode}")
                    }

                    if (managingChitId == c.id) {
                        members.forEach { m ->
                            val isJoined = c.memberIds.contains(m.id)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(m.name, style = MaterialTheme.typography.bodyMedium)
                                FilterChip(
                                    selected = isJoined,
                                    onClick = {
                                        if (isJoined) repo.removeMemberFromChit(c.id, m.id)
                                        else repo.assignMemberToChit(c.id, m.id)
                                    },
                                    label = { Text(if (isJoined) "Added ✓" else "+ Add") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionScreen(isTamil: Boolean, chits: List<ChitGroup>, members: List<Member>, collections: List<CollectionEntry>, repo: ChitRepository) {
    val context = LocalContext.current
    var selectedChitId by remember { mutableStateOf("") }
    var selectedMemberId by remember { mutableStateOf("") }
    var monthNo by remember { mutableStateOf("1") }
    var amount by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Cash") }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            if (chits.isNotEmpty() && members.isNotEmpty()) {
                val chit = chits.find { it.id == selectedChitId } ?: chits.first()
                val groupMembers = remember(chit, members) {
                    val filtered = members.filter { chit.memberIds.contains(it.id) }
                    filtered.ifEmpty { members }
                }
                val mem = groupMembers.find { it.id == selectedMemberId } ?: groupMembers.first()

                AppDropdownBox(
                    label = if (isTamil) "சீட்டு குழுவைத் தேர்ந்தெடு (Group)" else "Select Chit Group",
                    items = chits,
                    selectedItem = chit,
                    itemText = { it.displayTitle },
                    onItemSelected = {
                        selectedChitId = it.id
                        selectedMemberId = ""
                    }
                )

                AppDropdownBox(
                    label = if (isTamil) "உறுப்பினரைத் தேர்ந்தெடு (Member)" else "Select Member",
                    items = groupMembers,
                    selectedItem = mem,
                    itemText = { if (it.phone.isNotBlank()) "${it.name} (${it.phone})" else it.name },
                    onItemSelected = { selectedMemberId = it.id }
                )

                OutlinedTextField(value = monthNo, onValueChange = { monthNo = it }, label = { Text(if (isTamil) "மாத எண்" else "Month No") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text(if (isTamil) "வசூல் தொகை (₹)" else "Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Cash", "GPay", "Bank").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }

                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            val today = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
                            repo.addCollection(
                                CollectionEntry(
                                    chitId = chit.id, chitName = chit.displayTitle,
                                    memberId = mem.id, memberName = mem.name,
                                    monthNo = monthNo.toIntOrNull() ?: 1,
                                    amount = amt, mode = mode, date = today
                                )
                            ) { saved ->
                                amount = ""
                                PdfHelper.shareReceiptPdf(context, saved)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isTamil) "சேமி & PDF ரசீது" else "Save & Share PDF Receipt")
                }
            } else {
                Text(if (isTamil) "முதலில் உறுப்பினர் மற்றும் சீட்டைச் சேர்க்கவும்." else "Please add Members and Chits first.")
            }
        }
        items(collections) { col ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("[${col.receiptNo}] ${col.memberName} - ₹${col.amount.toInt()} (${col.mode})", fontWeight = FontWeight.Bold)
                    Text("${col.chitName} | Month ${col.monthNo} | ${col.date}")
                }
            }
        }
    }
}

@Composable
fun AuctionScreen(isTamil: Boolean, chits: List<ChitGroup>, members: List<Member>, auctions: List<AuctionEntry>, onAdd: (AuctionEntry) -> Unit) {
    var selectedChitId by remember { mutableStateOf("") }
    var selectedWinnerId by remember { mutableStateOf("") }
    var monthNo by remember { mutableStateOf("1") }
    var bidInput by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            if (chits.isNotEmpty() && members.isNotEmpty()) {
                val chit = chits.find { it.id == selectedChitId } ?: chits.first()
                val groupMembers = remember(chit, members) {
                    val filtered = members.filter { chit.memberIds.contains(it.id) }
                    filtered.ifEmpty { members }
                }
                val winner = groupMembers.find { it.id == selectedWinnerId } ?: groupMembers.first()

                AppDropdownBox(
                    label = if (isTamil) "சீட்டு குழுவைத் தேர்ந்தெடு (Group)" else "Select Chit Group",
                    items = chits,
                    selectedItem = chit,
                    itemText = { it.displayTitle },
                    onItemSelected = {
                        selectedChitId = it.id
                        selectedWinnerId = ""
                    }
                )

                AppDropdownBox(
                    label = if (isTamil) "வெற்றியாளர் பெயரைத் தேர்ந்தெடு (Winner)" else "Select Winner Name",
                    items = groupMembers,
                    selectedItem = winner,
                    itemText = { if (it.phone.isNotBlank()) "${it.name} (${it.phone})" else it.name },
                    onItemSelected = { selectedWinnerId = it.id }
                )

                OutlinedTextField(value = monthNo, onValueChange = { monthNo = it }, label = { Text(if (isTamil) "ஏல மாதம் (Auction Month)" else "Auction Month") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bidInput, onValueChange = { bidInput = it }, label = { Text(if (isTamil) "ஏலத் தள்ளுபடி தொகை (Bid ₹)" else "Bid Discount Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

                val bid = bidInput.toDoubleOrNull() ?: 0.0
                val comm = (chit.chitValue * chit.commissionPercent) / 100.0
                val dividend = if (chit.memberCount > 0) ((bid - comm).coerceAtLeast(0.0)) / chit.memberCount else 0.0
                val prize = (chit.chitValue - bid).coerceAtLeast(0.0)

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Commission (${chit.commissionPercent}%): ₹${comm.toInt()}")
                        Text("Dividend / Member: ₹${String.format("%.2f", dividend)}")
                        Text("Winner Prize: ₹${prize.toInt()}", fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        if (bid > 0) {
                            val today = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
                            onAdd(
                                AuctionEntry(
                                    chitId = chit.id, chitName = chit.displayTitle, monthNo = monthNo.toIntOrNull() ?: 1,
                                    date = today, bidAmount = bid, commissionAmount = comm,
                                    dividendPerMember = dividend, winnerMemberName = winner.name, prizeAmount = prize
                                )
                            )
                            bidInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isTamil) "ஏலத்தை உறுதி செய்" else "Confirm Auction")
                }
            } else {
                Text(if (isTamil) "முதலில் உறுப்பினர் மற்றும் சீட்டைச் சேர்க்கவும்." else "Please add Members and Chits first.")
            }
        }
        items(auctions) { a ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${a.chitName} (M-${a.monthNo}) - Winner: ${a.winnerMemberName}", fontWeight = FontWeight.Bold)
                    Text("Prize: ₹${a.prizeAmount.toInt()} | Dividend: ₹${String.format("%.2f", a.dividendPerMember)}")
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(isTamil: Boolean, chits: List<ChitGroup>, collections: List<CollectionEntry>, auctions: List<AuctionEntry>) {
    val context = LocalContext.current
    val today = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date()) }
    var reportTitle by remember { mutableStateOf("Daily Collection Report") }
    var reportLines by remember { mutableStateOf<List<String>>(emptyList()) }

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                reportTitle = "Daily Collection ($today)"
                val list = collections.filter { it.date == today }
                reportLines = list.map { "${it.memberName} | ${it.chitName} | ₹${it.amount.toInt()} (${it.mode})" } +
                        "TOTAL: ₹${list.sumOf { it.amount }.toInt()}"
            }, modifier = Modifier.weight(1f)) { Text("Daily") }

            Button(onClick = {
                reportTitle = "Group-wise Summary"
                reportLines = collections.groupBy { it.chitName }
                    .map { (k, v) -> "$k : ₹${v.sumOf { it.amount }.toInt()}" }
            }, modifier = Modifier.weight(1f)) { Text("Groups") }

            Button(onClick = {
                reportTitle = "Profit & Loss (Commission)"
                reportLines = auctions.map { "${it.chitName} (M-${it.monthNo}) : +₹${it.commissionAmount.toInt()}" } +
                        "TOTAL PROFIT: ₹${auctions.sumOf { it.commissionAmount }.toInt()}"
            }, modifier = Modifier.weight(1f)) { Text("P & L") }
        }

        Button(
            onClick = { if (reportLines.isNotEmpty()) PdfHelper.shareReportPdf(context, reportTitle, reportLines) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isTamil) "PDF அறிக்கையாகப் பகிர்" else "Export Report as PDF")
        }

        Card(modifier = Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(modifier = Modifier.padding(12.dp)) {
                item { Text(reportTitle, fontWeight = FontWeight.Bold) }
                items(reportLines) { line -> Text(line, modifier = Modifier.padding(vertical = 2.dp)) }
            }
        }
    }
}
