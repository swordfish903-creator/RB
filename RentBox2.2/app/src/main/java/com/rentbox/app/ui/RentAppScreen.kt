package com.rentbox.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rentbox.app.MainViewModel
import com.rentbox.app.data.Payment
import com.rentbox.app.data.Storage
import java.time.YearMonth

private val Bg = Color(0xFF14161A)
private val CardBg = Color(0xFF1E2228)
private val FieldBg = Color(0xFF262B33)
private val Accent = Color(0xFF5B8DEF)
private val Green = Color(0xFF43A047)
private val Red = Color(0xFFE57373)
private val TextMain = Color(0xFFECEFF4)
private val TextDim = Color(0xFF9AA3AE)

@Composable
fun RentApp(vm: MainViewModel) {
    val context = LocalContext.current
    val storages by vm.storages.collectAsState(initial = emptyList())
    val payments by vm.monthPayments.collectAsState(initial = emptyList())
    val recent by vm.recent.collectAsState(initial = emptyList())
    val month by vm.month.collectAsState()
    var tab by remember { mutableStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Storage?>(null) }
    var deleting by remember { mutableStateOf<Storage?>(null) }

    LaunchedEffect(storages.size) { if (tab > storages.size) tab = 0 }
    val current = storages.getOrNull(tab - 1)

    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = CardBg, primary = Accent)) {
        Scaffold(
            containerColor = Bg,
            topBar = {
                TopAppBar(
                    title = { Text("RentBox", color = TextMain, fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
                    actions = {
                        IconButton(onClick = {
                            com.rentbox.app.notify.ReminderScheduler.checkNow(context)
                            Toast.makeText(context, "Проверка напоминаний запущена", Toast.LENGTH_SHORT).show()
                        }) { Icon(Icons.Default.Notifications, null, tint = TextDim) }
                        IconButton(onClick = { vm.exportCsv(context, storages) { } }) {
                            Icon(Icons.Default.Download, null, tint = TextDim)
                        }
                        IconButton(onClick = { adding = true }) {
                            Icon(Icons.Default.Add, null, tint = Accent)
                        }
                    }
                )
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().background(Bg)) {
                ScrollableTabRow(
                    selectedTabIndex = tab,
                    containerColor = Bg,
                    contentColor = TextMain,
                    edgePadding = 12.dp
                ) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }) {
                        Text("Общая", color = if (tab == 0) Accent else TextDim,
                            modifier = Modifier.padding(12.dp))
                    }
                    storages.forEachIndexed { i, s ->
                        Tab(selected = tab == i + 1, onClick = { tab = i + 1 }) {
                            Text(s.name, color = if (tab == i + 1) Accent else TextDim,
                                modifier = Modifier.padding(12.dp))
                        }
                    }
                }
                if (tab == 0) {
                    GeneralTab(vm, storages, payments, recent,
                        onOpen = { tab = it + 1 },
                        onEdit = { editing = it },
                        onDelete = { deleting = it })
                } else {
                    current?.let { s ->
                        val paid = payments.any { it.storageId == s.id }
                        StorageTab(vm, s, paid, month,
                            onEdit = { editing = it },
                            onDelete = { deleting = it })
                    }
                }
            }
        }
    }

    if (adding) {
        StorageDialog(storage = null,
            onSave = { vm.saveStorage(it); adding = false },
            onDismiss = { adding = false })
    }
    editing?.let { s ->
        StorageDialog(storage = s,
            onSave = { vm.saveStorage(it); editing = null },
            onDismiss = { editing = null })
    }
    deleting?.let { s ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Удалить кладовку?", color = TextMain) },
            text = { Text("Кладовка «${s.name}» и история её платежей будут удалены.", color = TextDim) },
            confirmButton = {
                TextButton(onClick = { vm.deleteStorage(s); deleting = null }) {
                    Text("Удалить", color = Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Отмена", color = TextDim) }
            },
            containerColor = CardBg
        )
    }
}

@Composable
private fun MonthRow(vm: MainViewModel, month: YearMonth) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        IconButton(onClick = { vm.prevMonth() }) {
            Icon(Icons.Default.ChevronLeft, null, tint = Accent)
        }
        Box {
            TextButton(onClick = { menu = true }) {
                Text(monthLabel(month.year, month.monthValue), color = TextMain)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val today = YearMonth.now()
                for (i in 0..11) {
                    val ym = today.minusMonths(i.toLong())
                    DropdownMenuItem(
                        text = { Text(monthLabel(ym.year, ym.monthValue)) },
                        onClick = { vm.setMonth(ym); menu = false }
                    )
                }
            }
        }
        IconButton(onClick = { vm.nextMonth() }) {
            Icon(Icons.Default.ChevronRight, null, tint = Accent)
        }
    }
}

@Composable
private fun GeneralTab(
    vm: MainViewModel,
    storages: List<Storage>,
    payments: List<Payment>,
    recent: List<Payment>,
    onOpen: (Int) -> Unit,
    onEdit: (Storage) -> Unit,
    onDelete: (Storage) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val byId = storages.associateBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box {
                OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (storages.isEmpty()) "Кладовок пока нет" else "Выберите кладовку ▼",
                        color = TextMain)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    storages.forEachIndexed { i, s ->
                        DropdownMenuItem(
                            text = { Text(s.name) },
                            onClick = { menu = false; onOpen(i + 1) }
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCard("Ожидается", money(storages.sumOf { it.monthlyAmount }), 1f)
                SummaryCard("Поступило", money(payments.sumOf { it.amount }), 1f)
            }
        }
        item {
            Text("Оплачено ${payments.size} из ${storages.size}", color = TextDim, fontSize = 13.sp)
        }
        item { MonthRow(vm, vm.month.value) }
        item { Text("Кладовки в этом месяце", fontWeight = FontWeight.Bold, color = TextMain) }
        if (storages.isEmpty()) {
            item { Text("Добавьте первую кладовку кнопкой «+» вверху экрана", color = TextDim) }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    storages.forEachIndexed { i, s ->
                        val paid = payments.any { it.storageId == s.id }
                        Card(colors = CardDefaults.cardColors(containerColor = CardBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { onOpen(i + 1) }) {
                            Row(modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, color = TextMain, fontWeight = FontWeight.Bold)
                                    Text(s.address, color = TextDim, fontSize = 12.sp)
                                    Text(s.tenantName, color = TextDim, fontSize = 12.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(money(s.monthlyAmount), color = TextMain)
                                    Text(if (paid) "оплачено" else "не оплачено",
                                        color = if (paid) Green else Red, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item { Text("Последние платежи", fontWeight = FontWeight.Bold, color = TextMain) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recent.forEach { p ->
                        val s = byId[p.storageId]
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${s?.name ?: "?"} — ${s?.tenantName ?: ""}",
                                    color = TextMain, fontSize = 14.sp)
                                Text(ShortDate.format(java.util.Date(p.date)),
                                    color = TextDim, fontSize = 12.sp)
                            }
                            Text(money(p.amount), color = Green, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private val ShortDate = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("ru"))

@Composable
private fun SummaryCard(label: String, value: String, weight: Float) {
    Card(colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(weight)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, color = TextDim, fontSize = 12.sp)
            Text(value, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
private fun StorageTab(
    vm: MainViewModel,
    s: Storage,
    paid: Boolean,
    month: YearMonth,
    onEdit: (Storage) -> Unit,
    onDelete: (Storage) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MonthRow(vm, month)
        Card(colors = CardDefaults.cardColors(containerColor = CardBg),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Кладовка «${s.name}»", color = TextMain,
                    fontWeight = FontWeight.Bold, fontSize = 20.sp)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Арендатор", color = TextDim, fontSize = 12.sp)
                        Text(s.tenantName, color = TextMain, fontSize = 16.sp)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Телефон арендатора", color = TextDim, fontSize = 12.sp)
                        Text(s.tenantPhone, color = TextMain, fontSize = 16.sp)
                    }
                    IconButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("phone", s.tenantPhone))
                        Toast.makeText(context, "Номер скопирован", Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Default.ContentCopy, "копировать", tint = Accent) }
                    IconButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${s.tenantPhone}")))
                    }) { Icon(Icons.Default.Call, "позвонить", tint = Accent) }
                }

                Column {
                    Text("Адрес и номер кладовки", color = TextDim, fontSize = 12.sp)
                    Text(s.address, color = TextMain, fontSize = 16.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Сумма ежемесячного платежа", color = TextDim, fontSize = 12.sp)
                        Text(money(s.monthlyAmount), color = TextMain,
                            fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                    IconButton(onClick = { onEdit(s) }) {
                        Icon(Icons.Default.Edit, "изменить", tint = Accent)
                    }
                }

                Text("Дата платежа: ${formatDay(s.payDay)}", color = TextDim, fontSize = 13.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { vm.setPaid(s, true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (paid) Green else Green.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (paid) "Оплатил ✓" else "Оплатил", color = Color.White)
                    }
                    Button(
                        onClick = { vm.setPaid(s, false) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (paid) Red.copy(alpha = 0.35f) else Red
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (paid) "Не оплатил" else "Не оплатил ✗", color = Color.White)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { onEdit(s) }) { Icon(Icons.Default.Edit, null, tint = TextDim) }
            IconButton(onClick = { onDelete(s) }) { Icon(Icons.Default.Delete, null, tint = Red) }
        }
    }
}

@Composable
private fun StorageDialog(storage: Storage?, onSave: (Storage) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(storage?.name ?: "") }
    var address by remember { mutableStateOf(storage?.address ?: "") }
    var tenantName by remember { mutableStateOf(storage?.tenantName ?: "") }
    var tenantPhone by remember { mutableStateOf(storage?.tenantPhone ?: "") }
    var amount by remember { mutableStateOf(storage?.monthlyAmount?.toLong()?.toString() ?: "") }
    var payDay by remember { mutableStateOf(storage?.payDay?.toString() ?: "") }
    val ok = name.isNotBlank() && amount.toDoubleOrNull() != null &&
            payDay.toIntOrNull() in 1..31

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (storage == null) "Новая кладовка" else "Редактирование кладовки", color = TextMain) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it },
                    label = { Text("Название / номер кладовки") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it },
                    label = { Text("Адрес") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tenantName, onValueChange = { tenantName = it },
                    label = { Text("ФИО арендатора") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tenantPhone, onValueChange = { tenantPhone = it },
                    label = { Text("Телефон арендатора") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it },
                    label = { Text("Сумма платежа, ₽") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = payDay, onValueChange = { payDay = it },
                    label = { Text("День платежа (1–31)") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = ok, onClick = {
                onSave(Storage(
                    id = storage?.id ?: 0L,
                    name = name.trim(),
                    address = address.trim(),
                    tenantName = tenantName.trim(),
                    tenantPhone = tenantPhone.trim(),
                    monthlyAmount = amount.toDouble(),
                    payDay = payDay.toInt()
                ))
            }) { Text("Сохранить", color = if (ok) Accent else TextDim) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = TextDim) }
        },
        containerColor = CardBg
    )
}
