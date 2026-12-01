package com.saku.finance.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {
    val availableIcons: List<Pair<String, ImageVector>> = listOf(
        "restaurant" to Icons.Rounded.Restaurant,
        "coffee" to Icons.Rounded.Coffee,
        "directions_car" to Icons.Rounded.DirectionsCar,
        "shopping_bag" to Icons.Rounded.ShoppingBag,
        "receipt_long" to Icons.Rounded.ReceiptLong,
        "movie" to Icons.Rounded.Movie,
        "favorite" to Icons.Rounded.Favorite,
        "school" to Icons.Rounded.School,
        "home" to Icons.Rounded.Home,
        "smartphone" to Icons.Rounded.Smartphone,
        "payments" to Icons.Rounded.Payments,
        "card_giftcard" to Icons.Rounded.CardGiftcard,
        "storefront" to Icons.Rounded.Storefront,
        "trending_up" to Icons.Rounded.TrendingUp,
        "redeem" to Icons.Rounded.Redeem,
        "wallet" to Icons.Rounded.AccountBalanceWallet,
        "more_horiz" to Icons.Rounded.MoreHoriz
    )

    val presetColors: List<Long> = listOf(
        0xFFF43F5EL,
        0xFFF59E0BL,
        0xFF10B981L,
        0xFF3B82F6L,
        0xFF8B5CF6L,
        0xFFEC4899L,
        0xFF14B8A6L,
        0xFF6366F1L,
        0xFF06B6D4L,
        0xFF64748BL
    )

    fun resolve(iconKey: String): ImageVector {
        return availableIcons.firstOrNull { it.first == iconKey }?.second
            ?: Icons.Rounded.MoreHoriz
    }
}
