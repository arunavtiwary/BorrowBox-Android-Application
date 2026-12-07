package com.example.ca3projectrun2

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Navy = Color(0xFF123B32)
private val Blue = Color(0xFF1E6652)
private val Light = Color(0xFFF7F5EF)
private val SoftBlue = Color(0xFFE5EDE8)
private val Green = Color(0xFF287A58)
private val Amber = Color(0xFFD6B875)
private val Red = Color(0xFFB94B4B)

private val HeroBrush = Brush.linearGradient(
    colors = listOf(Navy, Blue, Color(0xFF2C7860))
)
data class User(val name: String, val email: String, val password: String, val regNo: String)

data class BorrowItem(
    val id: Int,
    val name: String,
    val category: String,
    val description: String,
    val owner: String,
    val image: String,
    val available: Boolean = true
)

data class BorrowRequest(
    val id: Int,
    val itemId: Int,
    val itemName: String,
    val image: String,
    val owner: String,
    val borrower: String,
    val status: String = "Pending"
)

private fun img(tag: String, lock: Int) = "https://loremflickr.com/600/400/$tag?lock=$lock"

private fun seedItems() = listOf(
    BorrowItem(1, "Scientific Calculator", "Electronics",
        "Casio fx-991 scientific calculator in great condition. Perfect for exams and labs.",
        "Rahul", img("calculator", 1)),
    BorrowItem(2, "Engineering Mathematics", "Books",
        "Engineering mathematics textbook with clean pages and no torn sheets.",
        "Priya", img("textbook", 2)),
    BorrowItem(3, "Laptop Charger", "Electronics",
        "65W universal laptop charger. Works with most laptop brands.",
        "Aman", img("charger", 3)),
    BorrowItem(4, "Cricket Bat", "Sports",
        "Good quality English willow cricket bat. Ideal for weekend matches.",
        "Rohit", img("cricket", 4)),
    BorrowItem(5, "Drawing Kit", "Stationery",
        "Complete engineering drawing kit with drafter, set squares and compass.",
        "Neha", img("drafting", 5)),
    BorrowItem(6, "Headphones", "Electronics",
        "Over-ear wireless headphones with great noise isolation.",
        "Simran", img("headphones", 6)),
    BorrowItem(7, "Acoustic Guitar", "Others",
        "Beginner friendly acoustic guitar, comes with a free pick set.",
        "Karan", img("guitar", 7))
)

private fun categoryIcon(c: String): ImageVector = when (c) {
    "Books" -> Icons.Default.Book
    "Electronics" -> Icons.Default.Devices
    "Sports" -> Icons.Default.SportsCricket
    "Stationery" -> Icons.Default.Edit
    "All" -> Icons.Default.GridView
    else -> Icons.Default.Inventory
}

private val categories = listOf("All", "Electronics", "Books", "Sports", "Stationery", "Others")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Blue,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFDBEAFE),
                    secondary = Navy,
                    secondaryContainer = Color(0xFFDBEAFE),
                    onSecondaryContainer = Navy,
                    background = Light,
                    surface = Color.White
                )
            ) {
                BorrowBoxApp()
            }
        }
    }
}

@Composable
fun BorrowBoxApp() {
    val users = remember {
        mutableStateListOf(User("Arunav", "arunav@lpu.in", "123456", "12345678"))
    }
    // Keep shared marketplace data when switching between accounts.
    val items = remember {
        mutableStateListOf<BorrowItem>().apply { addAll(seedItems()) }
    }
    val requests = remember { mutableStateListOf<BorrowRequest>() }
    var nextId by remember { mutableIntStateOf(100) }
    var currentUser by remember { mutableStateOf<User?>(null) }
    val user = currentUser

    if (user == null) {
        AuthScreen(users = users, onLoggedIn = { currentUser = it })
    } else {
        MainApp(
            user = user,
            items = items,
            requests = requests,
            nextId = nextId,
            onNextIdChange = { nextId = it },
            onLogout = { currentUser = null }
        )
    }
}

@Composable
fun AuthScreen(users: MutableList<User>, onLoggedIn: (User) -> Unit) {
    var isLogin by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun submit() {
        error = ""
        if (!isLogin && name.isBlank()) { error = "Please enter your name"; return }
        if (!email.contains("@") || !email.contains(".")) { error = "Enter a valid email"; return }
        if (password.length < 6) { error = "Password must be at least 6 characters"; return }
        loading = true
        scope.launch {
            delay(900)
            if (isLogin) {
                val u = users.find {
                    it.email.equals(email.trim(), true) && it.password == password
                }
                if (u == null) {
                    error = "Invalid email or password"
                    loading = false
                } else onLoggedIn(u)
            } else {
                if (users.any { it.email.equals(email.trim(), true) }) {
                    error = "An account with this email already exists"
                    loading = false
                } else {
                    val u = User(name.trim(), email.trim(), password, "1" + (1000000..9999999).random())
                    users.add(u)
                    onLoggedIn(u)
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Light)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp))
                .background(HeroBrush)
                .statusBarsPadding()
                .padding(vertical = 36.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Inventory, null, tint = Color.White,
                        modifier = Modifier.size(46.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("BorrowBox", color = Color.White, fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold)
                Text("Share more. Spend less.", color = SoftBlue, fontSize = 14.sp)
            }
        }

        Column(Modifier.padding(24.dp)) {
            Text(if (isLogin) "Welcome back" else "Create account",
                fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text(if (isLogin) "Login to continue" else "Join us Today!!!",
                color = Color.Gray)
            Spacer(Modifier.height(20.dp))

            if (!isLogin) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Full name") },
                    leadingIcon = { Icon(Icons.Default.Person, null) },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("Email") },
                leadingIcon = { Icon(Icons.Default.Email, null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Default.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(
                            if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            "Toggle password"
                        )
                    }
                },
                visualTransformation = if (showPass) VisualTransformation.None
                else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (error.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = Red, fontSize = 13.sp)
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { submit() },
                enabled = !loading,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White,
                        strokeWidth = 2.dp)
                } else {
                    Text(if (isLogin) "Login" else "Sign Up", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold)
                }
            }



            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isLogin) "New here?" else "Already have an account?", color = Color.Gray)
                TextButton(onClick = { isLogin = !isLogin; error = "" }) {
                    Text(if (isLogin) "Sign Up" else "Login", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MainApp(
    user: User,
    items: SnapshotStateList<BorrowItem>,
    requests: SnapshotStateList<BorrowRequest>,
    nextId: Int,
    onNextIdChange: (Int) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var selectedId by remember { mutableStateOf<Int?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    val selected = items.find { it.id == selectedId }
    val pendingReceived = requests.count {
        it.owner == user.name && it.status == "Pending"
    }

    fun setAvailable(id: Int, value: Boolean) {
        val i = items.indexOfFirst { it.id == id }
        if (i >= 0) items[i] = items[i].copy(available = value)
    }

    fun setStatus(r: BorrowRequest, status: String) {
        val i = requests.indexOfFirst { it.id == r.id }
        if (i >= 0) requests[i] = requests[i].copy(status = status)
    }

    BackHandler(enabled = selected != null) { selectedId = null }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                val tabs = listOf("Home", "Requests", "My Items", "Profile")
                val icons = listOf(
                    Icons.Default.Home, Icons.Default.Notifications,
                    Icons.Default.Inventory, Icons.Default.Person
                )
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index; selectedId = null },
                        icon = {
                            if (index == 1 && pendingReceived > 0) {
                                BadgedBox(badge = { Badge { Text("$pendingReceived") } }) {
                                    Icon(icons[index], title)
                                }
                            } else Icon(icons[index], title)
                        },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (selected != null) {
                ItemDetails(
                    item = selected,
                    isMine = selected.owner == user.name,
                    onBack = { selectedId = null },
                    onBorrow = {
                        val already = requests.any {
                            it.itemId == selected.id &&
                                    it.borrower == user.name &&
                                    it.status == "Pending"
                        }
                        if (selected.owner == user.name) {
                            Toast.makeText(context, "You cannot borrow your own item", Toast.LENGTH_SHORT).show()
                        } else if (!selected.available) {
                            Toast.makeText(context, "This item is not available", Toast.LENGTH_SHORT).show()
                        } else if (already) {
                            Toast.makeText(context, "You have already requested this item", Toast.LENGTH_SHORT).show()
                        } else {
                            requests.add(
                                BorrowRequest(
                                    id = nextId,
                                    itemId = selected.id,
                                    itemName = selected.name,
                                    image = selected.image,
                                    owner = selected.owner,
                                    borrower = user.name
                                )
                            )
                            onNextIdChange(nextId + 1)
                            Toast.makeText(context, "Request sent for ${selected.name}", Toast.LENGTH_SHORT).show()
                            selectedId = null
                            tab = 1
                        }
                    }
                )
            } else {
                when (tab) {
                    0 -> HomeScreen(user, items, { selectedId = it.id }, { showAdd = true })
                    1 -> RequestsScreen(
                        incomingRequests = requests.filter { it.owner == user.name },
                        sentRequests = requests.filter { it.borrower == user.name },
                        onAccept = {
                            setStatus(it, "Accepted")
                            setAvailable(it.itemId, false)
                        },
                        onReject = { setStatus(it, "Rejected") },
                        onReturn = {
                            setStatus(it, "Returned")
                            setAvailable(it.itemId, true)
                        }
                    )
                    2 -> MyItemsScreen(
                        items = items.filter { it.owner == user.name },
                        onDelete = { item ->
                            items.remove(item)
                            requests.removeAll { it.itemId == item.id }
                        },
                        onAdd = { showAdd = true }
                    )
                    3 -> ProfileScreen(
                        user = user,
                        listed = items.count { it.owner == user.name },
                        sentRequests = requests.count { it.borrower == user.name },
                        receivedRequests = requests.count { it.owner == user.name },
                        onLogout = onLogout
                    )
                }
            }
        }
    }

    if (showAdd) {
        AddItemDialog(
            onDismiss = { showAdd = false },
            onAdd = { name, desc, cat, image ->
                items.add(0, BorrowItem(nextId, name, cat, desc, user.name, image))
                onNextIdChange(nextId + 1)
                showAdd = false
                Toast.makeText(context, "Item listed!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun ItemImage(model: String, category: String, modifier: Modifier = Modifier) {
    SubcomposeAsyncImage(
        model = model,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = {
            Box(Modifier.fillMaxSize().background(Color(0xFFE5E7EB)),
                contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        },
        error = {
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFFDBEAFE), SoftBlue))),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIcon(category), null, tint = Blue, modifier = Modifier.size(36.dp))
            }
        }
    )
}

@Composable
fun Pill(text: String, color: Color) {
    Text(
        text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun ScreenHeader(title: String, subtitle: String = "") {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(HeroBrush)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (subtitle.isNotEmpty()) Text(subtitle, color = SoftBlue, fontSize = 13.sp)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, sub: String) {
    Column(
        Modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = SoftBlue, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, fontWeight = FontWeight.Bold, color = Navy)
        Text(sub, color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun HomeScreen(
    user: User,
    items: List<BorrowItem>,
    onItemClick: (BorrowItem) -> Unit,
    onAdd: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }

    val filtered = items.filter {
        it.available &&
                (category == "All" || it.category == category) &&
                (it.name.contains(search, true) || it.category.contains(search, true))
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(HeroBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Welcome, ${user.name} ", color = Color.White,
                            fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("What do you want to borrow today?", color = SoftBlue,
                            fontSize = 13.sp)
                    }
                    Box(
                        Modifier.size(46.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(user.name.take(1).uppercase(), color = Color.White,
                            fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = search, onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search items...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(c) },
                        leadingIcon = {
                            Icon(categoryIcon(c), null, Modifier.size(18.dp))
                        }
                    )
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Available Items (${filtered.size})", fontSize = 19.sp,
                    fontWeight = FontWeight.Bold, color = Navy)
                Button(onClick = onAdd, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    Text(" List Item")
                }
            }
        }

        if (filtered.isEmpty()) {
            item { EmptyState(Icons.Default.Search, "No items found", "Try another search or category") }
        }

        items(filtered, key = { it.id }) { item ->
            ItemCard(item, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                onItemClick(item)
            }
        }
    }
}

@Composable
fun ItemCard(item: BorrowItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemImage(item.image, item.category,
                Modifier.size(92.dp).clip(RoundedCornerShape(14.dp)))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp))
                Pill(item.category, Blue)
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, null, tint = Color.Gray,
                        modifier = Modifier.size(14.dp))
                    Text(" ${item.owner}", color = Color.Gray, fontSize = 12.sp)
                }
            }
            Pill(if (item.available) "Available" else "Borrowed",
                if (item.available) Green else Color.Gray)
        }
    }
}

@Composable
fun ItemDetails(item: BorrowItem, isMine: Boolean, onBack: () -> Unit, onBorrow: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(300.dp)) {
            ItemImage(item.image, item.category, Modifier.fillMaxSize())
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Navy)
            }
        }

        Column(
            Modifier
                .offset(y = (-28).dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Light)
                .padding(22.dp)
        ) {
            Text(item.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(item.category, Blue)
                Pill(if (item.available) "Available" else "Borrowed",
                    if (item.available) Green else Color.Gray)
            }

            Spacer(Modifier.height(18.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(HeroBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(item.owner.take(1).uppercase(), color = Color.White,
                            fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(item.owner, fontWeight = FontWeight.Bold)
                        Text("Item owner • Campus student", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("About this item", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Navy)
            Spacer(Modifier.height(6.dp))
            Text(item.description, color = Color.DarkGray, lineHeight = 22.sp)

            Spacer(Modifier.height(26.dp))

            Button(
                onClick = onBorrow,
                enabled = item.available && !isMine,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text(
                    if (isMine) "This is your item" else "Request to Borrow",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun RequestsScreen(
    incomingRequests: List<BorrowRequest>,
    sentRequests: List<BorrowRequest>,
    onAccept: (BorrowRequest) -> Unit,
    onReject: (BorrowRequest) -> Unit,
    onReturn: (BorrowRequest) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { ScreenHeader("Borrow Requests", "Manage received requests and track your borrowing") }

        item {
            Text(
                "Requests Received (${incomingRequests.size})",
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
                color = Navy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (incomingRequests.isEmpty()) {
            item {
                EmptyState(
                    Icons.Default.Inbox,
                    "No requests received",
                    "Requests for your listed items will appear here"
                )
            }
        }

        items(incomingRequests.reversed(), key = { "received-${it.id}" }) { request ->
            RequestCard(
                request = request,
                isIncoming = true,
                onAccept = { onAccept(request) },
                onReject = { onReject(request) },
                onReturn = { onReturn(request) }
            )
        }

        item {
            Text(
                "Requests Sent (${sentRequests.size})",
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
                color = Navy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (sentRequests.isEmpty()) {
            item {
                EmptyState(
                    Icons.Default.Send,
                    "No requests sent",
                    "Items you request to borrow will appear here"
                )
            }
        }

        items(sentRequests.reversed(), key = { "sent-${it.id}" }) { request ->
            RequestCard(
                request = request,
                isIncoming = false,
                onAccept = {},
                onReject = {},
                onReturn = {}
            )
        }
    }
}

@Composable
private fun RequestCard(
    request: BorrowRequest,
    isIncoming: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onReturn: () -> Unit
) {
    val statusColor = when (request.status) {
        "Pending" -> Amber
        "Accepted" -> Green
        "Rejected" -> Red
        else -> Blue
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemImage(
                    request.image,
                    "Others",
                    Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        request.itemName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (isIncoming) "Requested by: ${request.borrower}" else "Owner: ${request.owner}",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
                Pill(request.status, statusColor)
            }

            if (isIncoming && request.status == "Pending") {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAccept, shape = RoundedCornerShape(12.dp)) {
                        Text("Accept")
                    }
                    OutlinedButton(onClick = onReject, shape = RoundedCornerShape(12.dp)) {
                        Text("Reject")
                    }
                }
            }

            if (isIncoming && request.status == "Accepted") {
                Spacer(Modifier.height(12.dp))
                Button(onClick = onReturn, shape = RoundedCornerShape(12.dp)) {
                    Text("Mark Returned")
                }
            }
        }
    }
}

@Composable
fun MyItemsScreen(items: List<BorrowItem>, onDelete: (BorrowItem) -> Unit, onAdd: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { ScreenHeader("My Listings", "Manage your shared belongings") }
        item {
            Button(
                onClick = onAdd,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Text(" Add New Item")
            }
        }
        if (items.isEmpty()) {
            item {
                EmptyState(Icons.Default.Inventory, "You haven't listed anything",
                    "Share an item and help a fellow student")
            }
        }
        items(items, key = { it.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ItemImage(item.image, item.category,
                        Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.name, fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(item.category, color = Color.Gray, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Pill(if (item.available) "Available" else "Borrowed",
                            if (item.available) Green else Amber)
                    }
                    IconButton(onClick = { onDelete(item) }) {
                        Icon(Icons.Default.Delete, "Delete", tint = Red)
                    }
                }
            }
        }
    }
}

@Composable
fun AddItemDialog(onDismiss: () -> Unit, onAdd: (String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Electronics") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imageUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("List New Item", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFE8EEFB))
                        .clickable { picker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (imageUri != null) {
                        ItemImage(imageUri.toString(), category, Modifier.fillMaxSize())
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AddAPhoto, null, tint = Blue,
                                modifier = Modifier.size(36.dp))
                            Text("Tap to add a photo", color = Blue, fontSize = 13.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Item name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.drop(1).forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && description.isNotBlank()) {
                        onAdd(name.trim(), description.trim(), category,
                            imageUri?.toString() ?: "")
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Add Item") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ProfileScreen(
    user: User,
    listed: Int,
    sentRequests: Int,
    receivedRequests: Int,
    onLogout: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(HeroBrush)
                .statusBarsPadding()
                .padding(vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(92.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(user.name.take(1).uppercase(), color = Color.White,
                    fontSize = 40.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text(user.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Student Account", color = SoftBlue)
        }

        Column(Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("$listed", "Items Listed", Modifier.weight(1f))
                StatCard("$sentRequests", "Sent", Modifier.weight(1f))
                StatCard("$receivedRequests", "Received", Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            InfoRow(Icons.Default.Person, "Name", user.name)
            InfoRow(Icons.Default.Email, "Email", user.email)

            Spacer(Modifier.height(20.dp))
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Red)
                Text("  Logout", color = Red, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Blue)
            Text(label, color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun InfoRow(icon: ImageVector, title: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Blue)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, color = Color.Gray, fontSize = 12.sp)
                Text(value, fontWeight = FontWeight.Medium)
            }
        }
    }
}