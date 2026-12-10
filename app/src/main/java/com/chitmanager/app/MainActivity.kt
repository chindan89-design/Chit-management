package com.chitmanager.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

private val Navy = Color(0xFF14243A)
private val Teal = Color(0xFF13A58A)
private val Page = Color(0xFFF4F6FA)
private val Ink = Color(0xFF182536)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ChitManagerApp() }
    }
}

data class ChitGroup(val name: String, val value: Long, val members: Int, val months: Int, val commission: Double)
data class ChitMember(val name: String, val phone: String)
data class CollectionEntry(val member: String, val group: String, val amount: Long, val mode: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChitManagerApp() {
    var tamil by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var groups by remember { mutableStateOf(listOf<ChitGroup>()) }
    var members by remember { mutableStateOf(listOf<ChitMember>()) }
    var collections by remember { mutableStateOf(listOf<CollectionEntry>()) }
    var showChitForm by remember { mutableStateOf(false) }
    var showMemberForm by remember { mutableStateOf(false) }
    var showCollectionForm by remember { mutableStateOf(false) }

    val titles = if (tamil) listOf("முகப்பு", "உறுப்பினர்கள்", "சீட்டுகள்", "வசூல்", "ஏலம்")
                 else listOf("Home", "Members", "Chits", "Collection", "Auction")
    val icons = listOf(Icons.Default.Home, Icons.Default.People, Icons.Default.AccountBalance, Icons.Default.Payments, Icons.Default.Gavel)

    MaterialTheme(colorScheme = lightColorScheme(primary = Teal, secondary = Navy, background = Page)) {
        Scaffold(
            containerColor = Page,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("CHIT MANAGER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(if (tamil) "சீட்டு மேலாண்மை" else "Auction Chit Management", color = Color(0xFFB9CAD8), fontSize = 11.sp)
                        }
                    },
                    actions = {
                        TextButton(onClick = { tamil = !tamil }) {
                            Text(if (tamil) "EN" else "தமிழ்", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    titles.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icons[index], contentDescription = title) },
                            label = { Text(title, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, indicatorColor = Color(0xFFE0F4EF), selectedTextColor = Teal)
                        )
                    }
                }
            },
            floatingActionButton = {
                when (tab) {
                    1 -> FloatingActionButton(onClick = { showMemberForm = true }, containerColor = Teal, contentColor = Color.White) { Icon(Icons.Default.Add, null) }
                    2 -> FloatingActionButton(onClick = { showChitForm = true }, containerColor = Teal, contentColor = Color.White) { Icon(Icons.Default.Add, null) }
                    3 -> FloatingActionButton(onClick = { showCollectionForm = true }, containerColor = Teal, contentColor = Color.White) { Icon(Icons.Default.Add, null) }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (tab) {
                    0 -> Dashboard(tamil, groups.size, members.size, collections.sumOf { it.amount }, groups)
                    1 -> MembersScreen(tamil, members)
                    2 -> ChitsScreen(tamil, groups)
                    3 -> CollectionsScreen(tamil, collections)
                    else -> AuctionScreen(tamil, groups)
                }
            }
        }

        if (showChitForm) ChitForm(tamil, onDismiss = { showChitForm = false }, onSave = { groups = groups + it; showChitForm = false })
        if (showMemberForm) MemberForm(tamil, onDismiss = { showMemberForm = false }, onSave = { members = members + it; showMemberForm = false })
        if (showCollectionForm) CollectionForm(tamil, members, groups, onDismiss = { showCollectionForm = false }, onSave = { collections = collections + it; showCollectionForm = false })
    }
}

@Composable
private fun Dashboard(tamil: Boolean, groupCount: Int, memberCount: Int, collected: Long, groups: List<ChitGroup>) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text(if (tamil) "வணக்கம்!" else "Good morning!", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(if (tamil) "இன்றைய வணிக நிலவரம்" else "Here is your business overview", color = Color.Gray, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text(if (tamil) "மொத்த வசூல்" else "TOTAL COLLECTION", color = Color(0xFFB9CAD8), fontSize = 12.sp)
                    Text(money(collected), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(if (tamil) "பதிவான வசூல்" else "Recorded collections on this device", color = Color(0xFFB9CAD8), fontSize = 11.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(if (tamil) "செயலில் உள்ள சீட்டுகள்" else "Active Chits", groupCount.toString(), Icons.Default.AccountBalance, Modifier.weight(1f))
                StatCard(if (tamil) "உறுப்பினர்கள்" else "Members", memberCount.toString(), Icons.Default.People, Modifier.weight(1f))
            }
        }
        item {
            Text(if (tamil) "விரைவு செயல்பாடுகள்" else "QUICK OVERVIEW", fontWeight = FontWeight.Bold, color = Ink, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (tamil) "சமீபத்திய சீட்டுகள்" else "Recent chit groups", fontWeight = FontWeight.SemiBold, color = Ink)
                    if (groups.isEmpty()) EmptyHint(if (tamil) "இன்னும் சீட்டுகள் சேர்க்கப்படவில்லை" else "No chit groups yet. Tap Chits to create one.")
                    groups.takeLast(3).reversed().forEach { GroupRow(it) }
                }
            }
        }
        item { Text(if (tamil) "குறிப்பு: இது ஆரம்ப Prototype. தரவு தற்போது சாதன நினைவகத்தில் மட்டுமே உள்ளது." else "Prototype note: entries are currently held in app memory only; cloud sync and secure login are not connected yet.", color = Color.Gray, fontSize = 11.sp) }
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Teal)
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(title, fontSize = 11.sp, color = Color.Gray)
        }
    }
}

@Composable
private fun MembersScreen(tamil: Boolean, members: List<ChitMember>) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeading(if (tamil) "உறுப்பினர்கள்" else "Members", if (tamil) "உறுப்பினர் விவரங்களை நிர்வகிக்கவும்" else "Manage member profiles")
        if (members.isEmpty()) EmptyHint(if (tamil) "கீழே உள்ள + பொத்தானை அழுத்தி உறுப்பினரை சேர்க்கவும்" else "Tap + to add your first member")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(members) { member ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, null, tint = Teal, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column { Text(member.name, fontWeight = FontWeight.SemiBold, color = Ink); Text(member.phone, color = Color.Gray, fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChitsScreen(tamil: Boolean, groups: List<ChitGroup>) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeading(if (tamil) "சீட்டு குழுக்கள்" else "Chit Groups", if (tamil) "ஒவ்வொரு சீட்டுக்கும் தனி விதிமுறைகள்" else "Each group has its own configuration")
        if (groups.isEmpty()) EmptyHint(if (tamil) "+ அழுத்தி புதிய சீட்டை உருவாக்கவும்" else "Tap + to create a chit group")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(groups) { GroupRow(it) } }
    }
}

@Composable
private fun GroupRow(group: ChitGroup) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(group.name, fontWeight = FontWeight.Bold, color = Ink)
            Text("${money(group.value)}  •  ${group.members} members  •  ${group.months} months", color = Color.Gray, fontSize = 12.sp)
            Text("Commission: ${group.commission}%", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CollectionsScreen(tamil: Boolean, entries: List<CollectionEntry>) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeading(if (tamil) "வசூல்" else "Collection", if (tamil) "பெறப்பட்ட தவணைகளை பதிவு செய்யவும்" else "Record installment payments")
        if (entries.isEmpty()) EmptyHint(if (tamil) "+ அழுத்தி வசூலை பதிவு செய்யவும்" else "Tap + to record a collection")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries.reversed()) { e ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text(e.member, fontWeight = FontWeight.SemiBold, color = Ink); Text("${e.group} • ${e.mode}", color = Color.Gray, fontSize = 11.sp) }
                        Text(money(e.amount), color = Teal, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuctionScreen(tamil: Boolean, groups: List<ChitGroup>) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeading(if (tamil) "ஏல மேலாண்மை" else "Auction Management", if (tamil) "ஏல விவரங்களை பதிவு செய்யும் பகுதி" else "Prepare and review monthly auctions")
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Gavel, null, tint = Teal, modifier = Modifier.size(32.dp))
                Text(if (tamil) "ஏல பதிவு அடுத்த கட்டத்தில் இணைக்கப்படும்" else "Auction entry is the next implementation module", fontWeight = FontWeight.Bold, color = Ink)
                Text(if (tamil) "சீட்டு ஒப்பந்த விதிகள் உறுதி செய்யப்பட்ட பின் Discount, Commission, Dividend மற்றும் Prize Amount கணக்கீடுகள் இணைக்கப்படும்." else "Bid, commission, dividend allocation and prize settlement must follow each chit agreement and applicable rules.", color = Color.Gray, fontSize = 12.sp)
            }
        }
        if (groups.isNotEmpty()) Text(if (tamil) "உங்கள் சீட்டு குழுக்கள்: ${groups.size}" else "Configured chit groups: ${groups.size}", color = Ink)
    }
}

@Composable
private fun ScreenHeading(title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 14.dp)) { Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink); Text(subtitle, color = Color.Gray, fontSize = 12.sp) }
}

@Composable
private fun EmptyHint(message: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        Text(message, color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
private fun ChitForm(tamil: Boolean, onDismiss: () -> Unit, onSave: (ChitGroup) -> Unit) {
    var name by remember { mutableStateOf("") }; var value by remember { mutableStateOf("") }; var members by remember { mutableStateOf("") }; var months by remember { mutableStateOf("") }; var commission by remember { mutableStateOf("5") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (tamil) "புதிய சீட்டு" else "Create Chit Group") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FormField(if (tamil) "சீட்டு பெயர்" else "Chit group name", name, { name = it })
            FormField(if (tamil) "சீட்டு மதிப்பு (₹)" else "Chit value (₹)", value, { value = it }, true)
            FormField(if (tamil) "உறுப்பினர்கள் எண்ணிக்கை" else "Number of members", members, { members = it }, true)
            FormField(if (tamil) "கால அளவு (மாதங்கள்)" else "Duration (months)", months, { months = it }, true)
            FormField(if (tamil) "Commission %" else "Commission %", commission, { commission = it }, true)
        }
    }, confirmButton = { TextButton(enabled = name.isNotBlank() && value.toLongOrNull() != null && members.toIntOrNull() != null && months.toIntOrNull() != null && commission.toDoubleOrNull() != null, onClick = { onSave(ChitGroup(name.trim(), value.toLong(), members.toInt(), months.toInt(), commission.toDouble())) }) { Text(if (tamil) "சேமி" else "Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text(if (tamil) "ரத்து" else "Cancel") } })
}

@Composable
private fun MemberForm(tamil: Boolean, onDismiss: () -> Unit, onSave: (ChitMember) -> Unit) {
    var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (tamil) "புதிய உறுப்பினர்" else "Add Member") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { FormField(if (tamil) "பெயர்" else "Member name", name, { name = it }); FormField(if (tamil) "மொபைல் எண்" else "Mobile number", phone, { phone = it }, true) }
    }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(ChitMember(name.trim(), phone.trim())) }) { Text(if (tamil) "சேமி" else "Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text(if (tamil) "ரத்து" else "Cancel") } })
}

@Composable
private fun CollectionForm(tamil: Boolean, members: List<ChitMember>, groups: List<ChitGroup>, onDismiss: () -> Unit, onSave: (CollectionEntry) -> Unit) {
    var member by remember { mutableStateOf(members.firstOrNull()?.name ?: "") }; var group by remember { mutableStateOf(groups.firstOrNull()?.name ?: "") }; var amount by remember { mutableStateOf("") }; var mode by remember { mutableStateOf("Cash") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (tamil) "வசூல் பதிவு" else "Record Collection") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FormField(if (tamil) "உறுப்பினர் பெயர்" else "Member name", member, { member = it })
            FormField(if (tamil) "சீட்டு குழு" else "Chit group", group, { group = it })
            FormField(if (tamil) "பெற்ற தொகை (₹)" else "Amount received (₹)", amount, { amount = it }, true)
            Text(if (tamil) "Payment mode" else "Payment mode", color = Ink, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Cash", "GPay", "Bank").forEach { FilterChip(selected = mode == it, onClick = { mode = it }, label = { Text(it) }) } }
        }
    }, confirmButton = { TextButton(enabled = member.isNotBlank() && amount.toLongOrNull() != null, onClick = { onSave(CollectionEntry(member, group, amount.toLong(), mode)) }) { Text(if (tamil) "சேமி" else "Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text(if (tamil) "ரத்து" else "Cancel") } })
}

@Composable
private fun FormField(label: String, value: String, onValueChange: (String) -> Unit, numeric: Boolean = false) {
    OutlinedTextField(value = value, onValueChange = onValueChange, label = { Text(label, fontSize = 12.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text))
}

private fun money(amount: Long): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(amount).replace("₹", "₹ ")
