package com.chitmanager.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
                1 -> MembersScreen(isTamil, members) { repo.addMember(it) }
                2 -> ChitsScreen(isTamil, chits) { repo.addChitGroup(it) }
                3 -> CollectionScreen(isTamil, chits, members, collections, repo)
                4 -> AuctionScreen(isTamil, chits, members, auctions) { repo.addAuction(it) }
                5 -> ReportsScreen(isTamil, chits, collections, auctions)
            }
        }
    }
}

@Composable
fun DashboardScreen(isTamil: Boolean, chits: List<ChitGroup>, members: List<Member>, collections: List<CollectionEntry>) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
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
fun MembersScreen(isTamil: Boolean, members: List<Member>, onAdd: (Member) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var nominee by remember { mutableStateOf("") }
    var kyc by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isTamil) "உறுப்பினர் பெயர்" else "Member Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isTamil) "தொலைபேசி எண்" else "Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = nominee, onValueChange = { nominee = it }, label = { Text(if (isTamil) "வாரிசுதாரர் பெயர்" else "Nominee Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = kyc, onValueChange = { kyc = it }, label = { Text("KYC (Aadhaar / PAN)") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onAdd(Member(name = name, phone = phone, nomineeName = nominee, kycNumber = kyc))
                        name = ""; phone = ""; nominee = ""; kyc = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(if (isTamil) "உறுப்பினரைச் சேர்" else "Add Member")
            }
        }
        items(members) { m ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${m.name} (${m.phone})", fontWeight = FontWeight.Bold)
                    Text("Nominee: ${m.nomineeName} | KYC: ${m.kycNumber}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ChitsScreen(isTamil: Boolean, chits: List<ChitGroup>, onAdd: (ChitGroup) -> Unit) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var comm by remember { mutableStateOf("5") }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isTamil) "சீட்டு குழு பெயர்" else "Chit Group Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text(if (isTamil) "சீட்டு தொகை (₹)" else "Chit Value (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = count, onValueChange = { count = it }, label = { Text(if (isTamil) "உறுப்பினர் எண்ணிக்கை / மாதங்கள்" else "Members / Duration (Months)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = comm, onValueChange = { comm = it }, label = { Text(if (isTamil) "கமிஷன் %" else "Commission %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val v = amount.toDoubleOrNull() ?: 0.0
                    val c = count.toIntOrNull() ?: 0
                    val cm = comm.toDoubleOrNull() ?: 5.0
                    if (name.isNotBlank() && v > 0 && c > 0) {
                        onAdd(ChitGroup(name = name, chitValue = v, memberCount = c, durationMonths = c, commissionPercent = cm))
                        name = ""; amount = ""; count = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(if (isTamil) "புதிய சீட்டு உருவாக்கு" else "Create Chit Group")
            }
        }
        items(chits) { c ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${c.name} - ₹${c.chitValue.toInt()}", fontWeight = FontWeight.Bold)
                    Text("Monthly: ₹${c.monthlyInstallment.toInt()} | ${c.memberCount} Members | Comm: ${c.commissionPercent}%")
                }
            }
        }
    }
}

@Composable
fun CollectionScreen(isTamil: Boolean, chits: List<ChitGroup>, members: List<Member>, collections: List<CollectionEntry>, repo: ChitRepository) {
    val context = LocalContext.current
    var selectedChitIdx by remember { mutableIntStateOf(0) }
    var selectedMemberIdx by remember { mutableIntStateOf(0) }
    var monthNo by remember { mutableStateOf("1") }
    var amount by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Cash") }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            if (chits.isNotEmpty() && members.isNotEmpty()) {
                Text(if (isTamil) "சீட்டு: ${chits[selectedChitIdx].name}" else "Chit: ${chits[selectedChitIdx].name}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { selectedChitIdx = (selectedChitIdx + 1) % chits.size }) { Text("Change Chit") }
                    Button(onClick = { selectedMemberIdx = (selectedMemberIdx + 1) % members.size }) { Text("Member: ${members[selectedMemberIdx].name}") }
                }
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
                            val chit = chits[selectedChitIdx]
                            val mem = members[selectedMemberIdx]
                            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                            repo.addCollection(
                                CollectionEntry(
                                    chitId = chit.id, chitName = chit.name,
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
    var selectedChitIdx by remember { mutableIntStateOf(0) }
    var selectedWinnerIdx by remember { mutableIntStateOf(0) }
    var monthNo by remember { mutableStateOf("1") }
    var bidInput by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            if (chits.isNotEmpty() && members.isNotEmpty()) {
                val chit = chits[selectedChitIdx]
                val winner = members[selectedWinnerIdx]
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { selectedChitIdx = (selectedChitIdx + 1) % chits.size }) { Text("Chit: ${chit.name}") }
                    Button(onClick = { selectedWinnerIdx = (selectedWinnerIdx + 1) % members.size }) { Text("Winner: ${winner.name}") }
                }
                OutlinedTextField(value = monthNo, onValueChange = { monthNo = it }, label = { Text("Auction Month") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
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
                            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                            onAdd(
                                AuctionEntry(
                                    chitId = chit.id, chitName = chit.name, monthNo = monthNo.toIntOrNull() ?: 1,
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
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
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
                reportTitle = "Member-wise Summary"
                reportLines = collections.groupBy { it.memberName }
                    .map { (k, v) -> "$k : ₹${v.sumOf { it.amount }.toInt()}" }
            }, modifier = Modifier.weight(1f)) { Text("Member") }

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
