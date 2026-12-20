package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class PaymentMode(
    val id: String,
    val label: String,
    val shortLabel: String,
    val color: Color,
    val icon: ImageVector
) {
    UPI("UPI", "UPI", "UPI", Color(0xFF059669), Icons.Rounded.QrCode2),
    CASH("CASH", "Cash", "Cash", Color(0xFFF59E0B), Icons.Rounded.Payments),
    CARD("CARD", "Card", "Card", Color(0xFF6366F1), Icons.Rounded.CreditCard),
    BANK_TRANSFER("BANK_TRANSFER", "Bank Transfer", "Bank", Color(0xFF0EA5E9), Icons.Rounded.AccountBalance);

    companion object {
        fun fromId(id: String): PaymentMode = entries.firstOrNull { it.id == id } ?: UPI
    }
}

enum class ThemePreference(val id: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String): ThemePreference = entries.firstOrNull { it.id == id } ?: LIGHT
    }
}

data class SelectableIcon(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconRegistry {
    val allIcons: List<SelectableIcon> = listOf(
        SelectableIcon("restaurant", "Dining", Icons.Rounded.Restaurant),
        SelectableIcon("groceries", "Groceries", Icons.Rounded.LocalGroceryStore),
        SelectableIcon("fuel", "Fuel", Icons.Rounded.LocalGasStation),
        SelectableIcon("bills", "Bills", Icons.AutoMirrored.Rounded.ReceiptLong),
        SelectableIcon("travel", "Travel", Icons.Rounded.DirectionsCar),
        SelectableIcon("shopping", "Shopping", Icons.Rounded.ShoppingBag),
        SelectableIcon("medical", "Medical", Icons.Rounded.LocalHospital),
        SelectableIcon("work", "Work", Icons.Rounded.Work),
        SelectableIcon("misc", "Misc", Icons.Rounded.MoreHoriz),
        SelectableIcon("coffee", "Cafe", Icons.Rounded.Coffee),
        SelectableIcon("home", "Rent/Home", Icons.Rounded.Home),
        SelectableIcon("recharge", "Recharge", Icons.Rounded.PhoneAndroid),
        SelectableIcon("electricity", "Power", Icons.Rounded.Bolt),
        SelectableIcon("commute", "Transit", Icons.Rounded.Commute),
        SelectableIcon("flight", "Flights", Icons.Rounded.Flight),
        SelectableIcon("movie", "Fun", Icons.Rounded.Movie),
        SelectableIcon("education", "Study", Icons.Rounded.School),
        SelectableIcon("gift", "Gift", Icons.Rounded.CardGiftcard),
        SelectableIcon("pets", "Pets", Icons.Rounded.Pets),
        SelectableIcon("spark", "Other", Icons.Rounded.AutoAwesome)
    )

    private val iconMap = allIcons.associate { it.key to it.icon }

    fun iconFor(key: String): ImageVector = iconMap[key] ?: Icons.Rounded.MoreHoriz
}
