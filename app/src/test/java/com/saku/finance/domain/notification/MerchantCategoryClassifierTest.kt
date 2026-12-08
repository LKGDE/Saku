package com.saku.finance.domain.notification

import com.saku.finance.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MerchantCategoryClassifierTest {

    private fun expense(merchant: String, rawText: String = "") =
        MerchantCategoryClassifier.suggestCategoryName(
            merchant = merchant,
            rawText = rawText,
            type = TransactionType.EXPENSE
        )

    private fun income(merchant: String, rawText: String = "") =
        MerchantCategoryClassifier.suggestCategoryName(
            merchant = merchant,
            rawText = rawText,
            type = TransactionType.INCOME
        )

    @Test
    fun mapsFoodMerchantsAndFoodCourts() {
        assertEquals("Makan & Minum", expense("MIXUE TSM HO"))
        assertEquals("Makan & Minum", expense("FOOD COURT CENTRAL PARK"))
        assertEquals("Makan & Minum", expense("AYAM GEPREK BENS"))
        assertEquals("Makan & Minum", expense("KOPI KENANGAN"))
        assertEquals("Makan & Minum", expense("CHIKEN CRISPY"))
    }

    @Test
    fun mapsTimezoneAndTizoToEntertainment() {
        assertEquals("Hiburan", expense("TIMEZONE"))
        assertEquals("Hiburan", expense("TIZO"))
        assertEquals("Hiburan", expense("TIZO TIMEZONE"))
        assertEquals("Hiburan", expense("NETFLIX"))
    }

    @Test
    fun mapsConvenienceStoresAndToolsToShopping() {
        assertEquals("Belanja", expense("CIRCLE K"))
        assertEquals("Belanja", expense("INDOMARET"))
        assertEquals("Belanja", expense("ACE HARDWARE"))
        assertEquals("Belanja", expense("MR DIY"))
        assertEquals("Belanja", expense("TOOLS STATION"))
    }

    @Test
    fun mapsTransportBillsHealthAndEducation() {
        assertEquals("Transportasi", expense("SPBU PERTAMINA"))
        assertEquals("Transportasi", expense("GOJEK"))
        assertEquals("Transportasi", expense("TIKET PESAWAT GARUDA"))
        assertEquals("Tagihan & Utilitas", expense("PLN LISTRIK"))
        assertEquals("Kesehatan", expense("APOTEK KIMIA FARMA"))
        assertEquals("Pendidikan", expense("UDEMY COURSE"))
    }

    @Test
    fun matchesKeywordsInsideRawNotificationText() {
        assertEquals(
            "Makan & Minum",
            expense("Pembayaran QRIS", "Pembayaran QRIS untuk AYAM GEPREK sebesar Rp 20.000")
        )
    }

    @Test
    fun mapsIncomeCategories() {
        assertEquals("Gaji", income("GAJI PT MAJU"))
        assertEquals("Bonus", income("THR 2026"))
        assertEquals("Usaha", income("PENJUALAN TOKO ONLINE"))
        assertEquals("Investasi", income("DIVIDEN SAHAM"))
        assertEquals("Hadiah", income("HADIAH UNDIAN"))
    }

    @Test
    fun returnsNullForUnknownMerchant() {
        assertNull(expense("PEMBAYARAN"))
        assertNull(income("TRANSFER MASUK"))
    }
}
