package com.example.data

data class BilingualClause(
    val number: Int,
    val titleMs: String,
    val titleEn: String,
    val textMs: String,
    val textEn: String,
    val highlightTag: String? = null
)

object RentalTerms {
    val clauses: List<BilingualClause> = listOf(
        BilingualClause(
            number = 1,
            titleMs = "Keadaan Kenderaan",
            titleEn = "Vehicle Condition",
            textMs = "Saya mengaku menerima kenderaan tersebut dalam keadaan baik pada waktu penyewaan.",
            textEn = "I acknowledged receiving the above said vehicle in good condition at time of rental."
        ),
        BilingualClause(
            number = 2,
            titleMs = "Larangan Kegunaan Salah",
            titleEn = "Lawful Use Only",
            textMs = "Saya bersetuju bahawa kenderaan tersebut di atas tidak boleh digunakan untuk tujuan atau kegunaan yang menyalahi undang-undang negeri yang boleh mengakibatkan kenderaan tersebut dirampas.",
            textEn = "I agree the vehicle is/are not for illegal intention or usage that contravenes the law causing the vehicle to be confiscated."
        ),
        BilingualClause(
            number = 3,
            titleMs = "Kompaun & Saman",
            titleEn = "Traffic Offences & Summons",
            textMs = "Kesalahan jalanraya adalah tanggungjawab saya untuk menjelaskan sebarang kompaun atau saman.",
            textEn = "I am liable for any traffic offences, compound or summon incurred while possessing the vehicle."
        ),
        BilingualClause(
            number = 4,
            titleMs = "Tanggungjawab Penuh",
            titleEn = "Full Custody Until Return",
            textMs = "Saya mengaku bersetuju akan bertanggungjawab sepenuhnya ke atas kenderaan tersebut sehingga dipulangkan kepada empunya/tuan.",
            textEn = "I agree to undertake full responsibility on the vehicle until its return to the owner."
        ),
        BilingualClause(
            number = 5,
            titleMs = "Lebihan Insurans (Excess)",
            titleEn = "Insurance Excess Clause",
            textMs = "Saya difahamkan perlindungan insurans kenderaan tersebut di bawah excess RM 2,000.00 untuk kereta & van dan RM 500.00 untuk motosikal.",
            textEn = "I understand that the vehicle insurance cover is subjected to the Excess Clause of RM 2,000.00 for car & van and RM 500.00 for motorbike.",
            highlightTag = "Car/Van: RM 2,000 • Motorbike: RM 500"
        ),
        BilingualClause(
            number = 6,
            titleMs = "Caj Lewat Pemulangan",
            titleEn = "Late Return Surcharge",
            textMs = "Saya mengaku dan berjanji akan membayar tambahan sewa sekiranya lewat memulangkan kenderaan tersebut dengan kadar RM 20.00 untuk van, RM 10.00 untuk kereta, dan RM 5.00 untuk motosikal bagi setiap satu jam lewat.",
            textEn = "I agree and promise to pay extra charges for late return: Van RM 20.00, Car RM 10.00, and Motorbike RM 5.00 for every extra hour.",
            highlightTag = "Van RM 20/hr • Car RM 10/hr • Bike RM 5/hr"
        ),
        BilingualClause(
            number = 7,
            titleMs = "Ganti Rugi Kerosakan",
            titleEn = "Accident & Negligence Damage",
            textMs = "Saya mengaku akan membayar ganti rugi sekiranya kerosakan pada kenderaan disebabkan oleh kemalangan dan kecuaian saya sendiri.",
            textEn = "I will be liable for any damage on the vehicle for accidents or negligence on my behalf."
        ),
        BilingualClause(
            number = 8,
            titleMs = "Kehilangan Kunci",
            titleEn = "Lost Vehicle Key",
            textMs = "Sekiranya kehilangan kunci kenderaan, saya akan membayar ganti rugi mengikut jenis kunci kenderaan tersebut.",
            textEn = "For the incident of lost vehicle key, I shall pay for the replacement of the key type accordingly."
        )
    )
}
