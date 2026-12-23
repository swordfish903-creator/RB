package com.rentbox.app

import android.app.Application
import android.content.Context
import android.provider.MediaStore
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rentbox.app.data.AppDatabase
import com.rentbox.app.data.Payment
import com.rentbox.app.data.Storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).dao()
    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    val storages: Flow<List<Storage>> = dao.storages()
    val recent: Flow<List<Payment>> = dao.recent()
    val monthPayments: Flow<List<Payment>> =
        _month.flatMapLatest { dao.monthPayments(it.year, it.monthValue) }

    fun prevMonth() { _month.value = _month.value.minusMonths(1) }
    fun nextMonth() { _month.value = _month.value.plusMonths(1) }
    fun setMonth(ym: YearMonth) { _month.value = ym }

    fun saveStorage(s: Storage) = viewModelScope.launch {
        if (s.id == 0L) dao.insertStorage(s) else dao.updateStorage(s)
    }

    fun deleteStorage(s: Storage) = viewModelScope.launch { dao.deleteStorage(s) }

    fun setPaid(s: Storage, paid: Boolean) = viewModelScope.launch {
        val m = _month.value
        if (paid) {
            dao.insertPayment(
                Payment(
                    storageId = s.id,
                    year = m.year,
                    month = m.monthValue,
                    amount = s.monthlyAmount,
                    date = System.currentTimeMillis()
                )
            )
        } else {
            dao.deletePayment(s.id, m.year, m.monthValue)
        }
    }

    fun exportCsv(context: Context, storages: List<Storage>, onDone: () -> Unit) =
        viewModelScope.launch {
            val payments = dao.allPayments()
            val byId = storages.associateBy { it.id }
            val df = SimpleDateFormat("dd.MM.yyyy", Locale("ru"))
            val sb = StringBuilder("\uFEFFДата оплаты;Кладовка;Адрес;Арендатор;Телефон;Сумма, руб\r\n")
            for (p in payments) {
                val s = byId[p.storageId]
                sb.append(df.format(Date(p.date))).append(';')
                sb.append(s?.name ?: "").append(';')
                sb.append(s?.address ?: "").append(';')
                sb.append(s?.tenantName ?: "").append(';')
                sb.append(s?.tenantPhone ?: "").append(';')
                sb.append(p.amount.toLong()).append("\r\n")
            }
            withContext(Dispatchers.Main) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, "RentBox_payments.csv")
                        put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment_DIR_DOWNLOADS())
                    }
                    val uri = context.contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                    )
                    uri?.let {
                        context.contentResolver.openOutputStream(it)?.use { os ->
                            os.write(sb.toString().toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "CSV сохранён в Загрузки", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Ошибка экспорта: ${e.message}", Toast.LENGTH_LONG).show()
                }
                onDone()
            }
        }

    private fun Environment_DIR_DOWNLOADS() = android.os.Environment.DIRECTORY_DOWNLOADS
}
