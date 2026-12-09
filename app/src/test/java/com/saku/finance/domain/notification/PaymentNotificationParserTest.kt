package com.saku.finance.domain.notification

import com.saku.finance.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentNotificationParserTest {

    private fun payload(
        title: String,
        text: String,
        bigText: String = ""
    ) = PaymentNotificationPayload(
        packageName = "id.co.seabank",
        title = title,
        text = text,
        bigText = bigText,
        postTimeMillis = 1_770_000_000_000L
    )

    @Test
    fun parsesSeabankQrisPaymentToMixue() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran QRIS berhasil",
                text = "Pembayaran QRIS untuk MIXUE TSM HO sebesar Rp 15.000"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals(15_000L, result.amount)
        assertEquals("MIXUE TSM HO", result.merchant)
        assertEquals(1_770_000_000_000L, result.timestampMillis)
    }

    @Test
    fun parsesSeabankPaymentAtTimezone() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran berhasil",
                text = "Pembayaran berhasil di TIMEZONE sebesar Rp 50.000"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals(50_000L, result.amount)
        assertEquals("TIMEZONE", result.merchant)
    }

    @Test
    fun parsesTizoAsSpending() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran QRIS berhasil",
                text = "Pembayaran QRIS untuk TIZO sebesar Rp 20.000"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals(20_000L, result.amount)
        assertEquals("TIZO", result.merchant)
    }

    @Test
    fun parsesIncomingDanaTransfer() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Dana Masuk",
                text = "Dana Masuk sebesar Rp 250.000 dari BUDI"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals(250_000L, result.amount)
        assertEquals("BUDI", result.merchant)
    }

    @Test
    fun parsesOutgoingTransfer() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Transfer berhasil",
                text = "Transfer berhasil ke BUDI sebesar Rp 100.000"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals(100_000L, result.amount)
        assertEquals("BUDI", result.merchant)
    }

    @Test
    fun parsesBiFastTransferAndAddsAdminFee() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Bank Jago",
                text = "BI-FAST: transfer IDR 2,715,000.00 ke Lestari Handayani - Permata " +
                    "berhasil. Biaya IDR 1,000.00"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals(2_716_000L, result.amount)
        assertEquals("Lestari Handayani - Permata", result.merchant)
    }

    @Test
    fun addsAdminFeeToQrisPayment() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran berhasil",
                text = "Pembayaran QRIS Rp 15.000. Biaya admin Rp 1.000"
            )
        )

        requireNotNull(result)
        assertEquals(16_000L, result.amount)
    }

    @Test
    fun prefersStatedTotalOverAddingFeeAgain() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran berhasil",
                text = "Pembayaran Rp 15.000. Biaya admin Rp 1.000. Total Rp 16.000"
            )
        )

        requireNotNull(result)
        assertEquals(16_000L, result.amount)
    }

    @Test
    fun doesNotTreatItemNamedBiayaAsAdminFee() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran berhasil",
                text = "Pembayaran biaya sekolah Rp 500.000"
            )
        )

        requireNotNull(result)
        assertEquals(500_000L, result.amount)
    }

    @Test
    fun handlesAdminFeeBeforeTransferAmount() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Transfer berhasil",
                text = "Biaya admin Rp 1.000. Transfer Rp 100.000 ke BUDI berhasil"
            )
        )

        requireNotNull(result)
        assertEquals(101_000L, result.amount)
        assertEquals("BUDI", result.merchant)
    }

    @Test
    fun parsesIncomingBiFastTransferWithoutAddingFee() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "BI-FAST masuk",
                text = "BI-FAST masuk IDR 100,000.00 dari BUDI"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals(100_000L, result.amount)
        assertEquals("BUDI", result.merchant)
    }

    @Test
    fun treatsTransferIntoOwnAccountAsIncome() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Transaksi berhasil",
                text = "Transfer dari BUDI ke rekening Anda berhasil sebesar Rp 100.000"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals(100_000L, result.amount)
        assertEquals("BUDI", result.merchant)
    }

    @Test
    fun parsesIndonesianAndEnglishAmountFormats() {
        val cases = mapOf(
            "Pembayaran berhasil sebesar Rp 1.500.000" to 1_500_000L,
            "Pembayaran berhasil sebesar Rp1.500.000,00" to 1_500_000L,
            "Pembayaran berhasil sebesar Rp 1,5jt" to 1_500_000L,
            "Pembayaran berhasil sebesar Rp 15rb" to 15_000L,
            "Pembayaran berhasil sebesar IDR 15,000" to 15_000L,
            "Pembayaran berhasil sebesar Rp 12.345" to 12_345L
        )

        cases.forEach { (text, expected) ->
            val result = PaymentNotificationParser.parse(
                payload(title = "Pembayaran berhasil", text = text)
            )
            requireNotNull(result) { "Could not parse: $text" }
            assertEquals(expected, result.amount)
        }
    }

    @Test
    fun readsBigTextWhenTextIsMissing() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran QRIS berhasil",
                text = "",
                bigText = "Pembayaran QRIS untuk MIXUE TSM HO sebesar Rp 25.000"
            )
        )

        requireNotNull(result)
        assertEquals(25_000L, result.amount)
        assertEquals("MIXUE TSM HO", result.merchant)
    }

    @Test
    fun ignoresOtpAndPromoNotifications() {
        assertNull(
            PaymentNotificationParser.parse(
                payload(
                    title = "Kode OTP",
                    text = "Kode verifikasi pembayaran Anda 123456. Jangan bagikan."
                )
            )
        )
        assertNull(
            PaymentNotificationParser.parse(
                payload(
                    title = "Promo spesial",
                    text = "Pembayaran QRIS diskon Rp 10.000 dengan voucher promo"
                )
            )
        )
    }

    @Test
    fun ignoresTopUpAndFailedPayments() {
        assertNull(
            PaymentNotificationParser.parse(
                payload(
                    title = "Top Up berhasil",
                    text = "Top Up saldo Rp 100.000 berhasil"
                )
            )
        )
        assertNull(
            PaymentNotificationParser.parse(
                payload(
                    title = "Pembayaran gagal",
                    text = "Pembayaran QRIS sebesar Rp 15.000 gagal"
                )
            )
        )
        assertNull(
            PaymentNotificationParser.parse(
                payload(
                    title = "Pembayaran diproses",
                    text = "Pembayaran QRIS sebesar Rp 15.000 sedang diproses"
                )
            )
        )
    }

    @Test
    fun parsesPaymentReceiptThatMentionsCashback() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Pembayaran berhasil",
                text = "Pembayaran QRIS di MIXUE sebesar Rp 15.000. Cashback 5% untuk Anda."
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals(15_000L, result.amount)
        assertEquals("MIXUE", result.merchant)
    }

    @Test
    fun treatsIncomingTransferWithSuccessWordingAsIncome() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Transaksi berhasil",
                text = "Transfer berhasil masuk ke rekening Anda sebesar Rp 100.000 dari BUDI"
            )
        )

        requireNotNull(result)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals(100_000L, result.amount)
        assertEquals("BUDI", result.merchant)
    }

    @Test
    fun trimsTrailingSentenceFromIncomingMerchant() {
        val result = PaymentNotificationParser.parse(
            payload(
                title = "Dana Masuk",
                text = "Dana Masuk Rp 250.000 dari BUDI telah masuk ke saldo DANA kamu"
            )
        )

        requireNotNull(result)
        assertEquals("BUDI", result.merchant)
    }

    @Test
    fun ignoresNotificationsWithoutAmountOrTransactionKeyword() {
        assertNull(
            PaymentNotificationParser.parse(
                payload(title = "Pembayaran QRIS berhasil", text = "Pembayaran QRIS untuk MIXUE")
            )
        )
        assertNull(
            PaymentNotificationParser.parse(
                payload(title = "Saku", text = "Saldo tersedia Rp 100.000")
            )
        )
    }
}
