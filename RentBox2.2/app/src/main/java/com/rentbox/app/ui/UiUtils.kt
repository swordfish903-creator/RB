package com.rentbox.app.ui

import java.util.Locale

fun money(v: Double): String = String.format(Locale("ru"), "%,.0f ₽", v)

val monthNames = listOf(
    "январь", "февраль", "март", "апрель", "май", "июнь",
    "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь"
)

fun monthLabel(y: Int, m: Int): String = "${monthNames[m - 1]} $y"

fun formatDay(day: Int): String = "ежемесячно $day-го числа"
