package com.saku.finance.domain.notification

import com.saku.finance.domain.model.TransactionType
import kotlin.math.abs

/**
 * Maps a merchant or notification text to one of Saku's default categories.
 *
 * Matching is intentionally fuzzy for common merchant-name typos such as
 * "CHIKEN" or "CHICKN", while short keywords still require an exact token so
 * things like "mie" do not match random words.
 */
object MerchantCategoryClassifier {

    private data class Rule(
        val categoryName: String,
        val keywords: List<String>
    )

    private val expenseRules = listOf(
        Rule(
            categoryName = "Makan & Minum",
            keywords = listOf(
                "makan", "minum", "makanan", "minuman", "resto", "restoran", "cafe", "kafe",
                "coffee", "kopi", "warung", "kedai", "dapur", "kitchen", "food", "foodcourt",
                "food court", "catering", "bakery", "roti", "cake", "kue", "donat", "donut",
                "ice cream", "es krim", "dessert", "boba", "tea", "teh", "juice", "jus",
                "smoothie", "ayam", "chicken", "chiken", "chickn", "geprek", "penyet", "bebek",
                "sate", "soto", "bakso", "mie", "nasi", "padang", "warteg", "martabak",
                "pizza", "burger", "kebab", "dimsum", "sushi", "ramen", "udon", "kwetiau",
                "bihun", "seafood", "ikan", "telur", "pecel", "gado", "siomay", "batagor",
                "pempek", "jajan", "snack", "cemilan", "mixue", "chatime", "starbucks", "jco",
                "dunkin", "kfc", "mcd", "mcdonald", "burger king", "a&w", "hokben",
                "yoshinoya", "solaria", "bakmi", "sushitei", "shabu", "steak", "hotpot",
                "korean bbq", "tacos", "takoyaki", "warung steak", "cimol", "cilok"
            )
        ),
        Rule(
            categoryName = "Hiburan",
            keywords = listOf(
                "timezone", "tizo", "bioskop", "cinema", "xxi", "cgv", "cinepolis", "movie",
                "nonton", "film", "game", "gaming", "arcade", "bowling", "karaoke", "netflix",
                "spotify", "viu", "vidio", "disney", "steam", "playstation", "psn", "nintendo",
                "xbox", "tiket bioskop", "tiket konser", "movie ticket", "konser", "concert",
                "museum", "dufan", "ancol",
                "waterpark", "theme park", "ice rink", "billiard", "biliar"
            )
        ),
        Rule(
            categoryName = "Transportasi",
            keywords = listOf(
                "grab", "gojek", "maxim", "indriver", "ojek", "taxi", "taksi", "bensin",
                "pertamina", "spbu", "shell", "parkir", "parking", "tol", "e-toll", "etoll",
                "krl", "mrt", "lrt", "transjakarta", "kai", "kereta", "bus", "damri", "travel",
                "tiket pesawat", "garuda", "lion air", "citilink", "batik air", "airasia",
                "pelni", "ferry", "stasiun", "bandara"
            )
        ),
        Rule(
            categoryName = "Tagihan & Utilitas",
            keywords = listOf(
                "pln", "listrik", "token listrik", "pdam", "indihome", "telkom", "internet",
                "wifi", "pulsa", "paket data", "telkomsel", "indosat", "xl", "axis", "tri",
                "smartfren", "by.u", "bpjs", "asuransi", "insurance", "tagihan", "cicilan",
                "kredit", "gas", "pbb", "pajak"
            )
        ),
        Rule(
            categoryName = "Kesehatan",
            keywords = listOf(
                "apotek", "apotik", "pharmacy", "klinik", "clinic", "rumah sakit", "hospital",
                "dokter", "doctor", "guardian", "kimia farma", "watsons", "vitamin", "gym",
                "fitness", "dental", "gigi", "optik", "laboratorium"
            )
        ),
        Rule(
            categoryName = "Pendidikan",
            keywords = listOf(
                "sekolah", "school", "kampus", "universitas", "university", "kuliah", "kursus",
                "course", "udemy", "coursera", "buku", "book", "spp", "tuition", "bimbel",
                "les", "perpustakaan"
            )
        ),
        Rule(
            categoryName = "Belanja",
            keywords = listOf(
                "shopee", "tokopedia", "lazada", "blibli", "tiktok shop", "bukalapak", "zalora",
                "uniqlo", "h&m", "zara", "ikea", "informa", "hartono", "electronic city",
                "ace hardware", "mr diy", "hardware", "tools", "tool", "bangunan", "material",
                "lampu", "cat", "toko", "store", "shop", "mall", "supermarket", "hypermart",
                "carrefour", "transmart", "ranch market", "farmers market", "indomaret",
                "alfamart", "circle k", "family mart", "lawson", "minimarket", "mini market",
                "grosir", "wholesale", "belanja", "shopping"
            )
        )
    )

    private val incomeRules = listOf(
        Rule(
            categoryName = "Gaji",
            keywords = listOf("gaji", "salary", "payroll", "upah", "honor", "honorarium")
        ),
        Rule(
            categoryName = "Bonus",
            keywords = listOf("bonus", "thr", "tunjangan", "insentif", "incentive", "komisi", "commission")
        ),
        Rule(
            categoryName = "Usaha",
            keywords = listOf("usaha", "bisnis", "business", "penjualan", "omzet", "omset", "jualan", "supplier", "vendor")
        ),
        Rule(
            categoryName = "Investasi",
            keywords = listOf("investasi", "investment", "dividen", "dividend", "bunga", "interest", "reksadana", "saham", "stock", "crypto", "bitcoin", "deposito")
        ),
        Rule(
            categoryName = "Hadiah",
            keywords = listOf("hadiah", "gift", "giveaway")
        )
    )

    fun suggestCategoryName(
        merchant: String,
        rawText: String,
        type: TransactionType
    ): String? {
        val haystack = normalize("$merchant $rawText")
        if (haystack.isBlank()) return null

        val rules = when (type) {
            TransactionType.EXPENSE -> expenseRules
            TransactionType.INCOME -> incomeRules
        }
        val tokens = haystack.split(' ').filter { it.isNotBlank() }.toSet()

        return rules
            .firstOrNull { rule -> rule.keywords.any { matches(haystack, tokens, it) } }
            ?.categoryName
    }

    private fun matches(haystack: String, tokens: Set<String>, keyword: String): Boolean {
        val normalizedKeyword = normalize(keyword)
        if (normalizedKeyword.isBlank()) return false

        if (normalizedKeyword.contains(' ')) {
            return haystack.contains(normalizedKeyword)
        }
        if (normalizedKeyword.length <= 3) {
            return tokens.contains(normalizedKeyword)
        }
        if (haystack.contains(normalizedKeyword)) {
            return true
        }
        if (normalizedKeyword.length < 5) {
            return false
        }

        val maxDistance = if (normalizedKeyword.length >= 8) 2 else 1
        return tokens.any { token ->
            token.length >= 4 &&
                abs(token.length - normalizedKeyword.length) <= maxDistance &&
                levenshteinDistance(token, normalizedKeyword) <= maxDistance
        }
    }

    private fun normalize(value: String): String {
        return value
            .lowercase()
            .replace(Regex("""[^a-z0-9&]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun levenshteinDistance(left: String, right: String): Int {
        if (left == right) return 0
        if (left.isEmpty()) return right.length
        if (right.isEmpty()) return left.length

        var previous = IntArray(right.length + 1) { it }
        var current = IntArray(right.length + 1)

        for (i in left.indices) {
            current[0] = i + 1
            for (j in right.indices) {
                val substitutionCost = if (left[i] == right[j]) 0 else 1
                current[j + 1] = minOf(
                    current[j] + 1,
                    previous[j + 1] + 1,
                    previous[j] + substitutionCost
                )
            }
            val swap = previous
            previous = current
            current = swap
        }

        return previous[right.length]
    }
}
