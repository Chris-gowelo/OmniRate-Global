package com.example.data.model

data class CurrencyInfo(
    val code: String,
    val name: String,
    val symbol: String,
    val flag: String,
    val region: String,
    val baselineUsdRate: Double,
    val isCommodity: Boolean = false
)

/**
 * Comprehensive ISO-4217 catalog of 165+ global fiat currencies and precious-metal commodities.
 * Baseline USD rates serve as an instant cold-start seed when offline before the first API sync.
 */
object CurrencyCatalog {
    val all: List<CurrencyInfo> = listOf(
        // Major & Reserve Currencies
        CurrencyInfo("USD", "US Dollar", "$", "🇺🇸", "North America", 1.0),
        CurrencyInfo("EUR", "Euro", "€", "🇪🇺", "Europe", 0.945),
        CurrencyInfo("GBP", "British Pound Sterling", "£", "🇬🇧", "Europe", 0.788),
        CurrencyInfo("JPY", "Japanese Yen", "¥", "🇯🇵", "Asia-Pacific", 153.8),
        CurrencyInfo("CHF", "Swiss Franc", "CHF", "🇨🇭", "Europe", 0.882),
        CurrencyInfo("CAD", "Canadian Dollar", "CA$", "🇨🇦", "North America", 1.398),
        CurrencyInfo("AUD", "Australian Dollar", "A$", "🇦🇺", "Oceania", 1.535),
        CurrencyInfo("NZD", "New Zealand Dollar", "NZ$", "🇳🇿", "Oceania", 1.695),
        CurrencyInfo("CNY", "Chinese Yuan Renminbi", "¥", "🇨🇳", "Asia-Pacific", 7.24),
        CurrencyInfo("CNH", "Chinese Yuan (Offshore)", "¥", "🇭🇰", "Asia-Pacific", 7.25),

        // Key African & Emerging Trade Corridors
        CurrencyInfo("MWK", "Malawian Kwacha", "MK", "🇲🇼", "Africa", 1734.0),
        CurrencyInfo("ZAR", "South African Rand", "R", "🇿🇦", "Africa", 18.08),
        CurrencyInfo("KES", "Kenyan Shilling", "KSh", "🇰🇪", "Africa", 129.2),
        CurrencyInfo("NGN", "Nigerian Naira", "₦", "🇳🇬", "Africa", 1645.0),
        CurrencyInfo("GHS", "Ghanaian Cedi", "₵", "🇬🇭", "Africa", 15.85),
        CurrencyInfo("TZS", "Tanzanian Shilling", "TSh", "🇹🇿", "Africa", 2645.0),
        CurrencyInfo("UGX", "Ugandan Shilling", "USh", "🇺🇬", "Africa", 3675.0),
        CurrencyInfo("ZMW", "Zambian Kwacha", "ZK", "🇿🇲", "Africa", 27.35),
        CurrencyInfo("BWP", "Botswana Pula", "P", "🇧🇼", "Africa", 13.62),
        CurrencyInfo("EGP", "Egyptian Pound", "E£", "🇪🇬", "Africa", 49.45),
        CurrencyInfo("MAD", "Moroccan Dirham", "MAD", "🇲🇦", "Africa", 9.95),
        CurrencyInfo("ETB", "Ethiopian Birr", "Br", "🇪🇹", "Africa", 124.5),
        CurrencyInfo("RWF", "Rwandan Franc", "FRw", "🇷🇼", "Africa", 1368.0),
        CurrencyInfo("MZN", "Mozambican Metical", "MT", "🇲🇿", "Africa", 63.9),
        CurrencyInfo("NAD", "Namibian Dollar", "N$", "🇳🇦", "Africa", 18.08),
        CurrencyInfo("SZL", "Swazi Lilangeni", "L", "🇸🇿", "Africa", 18.08),
        CurrencyInfo("LSL", "Lesotho Loti", "L", "🇱🇸", "Africa", 18.08),
        CurrencyInfo("MUR", "Mauritian Rupee", "₨", "🇲🇺", "Africa", 46.6),
        CurrencyInfo("AOA", "Angolan Kwanza", "Kz", "🇦🇴", "Africa", 912.0),
        CurrencyInfo("DZD", "Algerian Dinar", "د.ج", "🇩🇿", "Africa", 133.8),
        CurrencyInfo("TND", "Tunisian Dinar", "د.ت", "🇹🇳", "Africa", 3.14),
        CurrencyInfo("XOF", "West African CFA Franc", "CFA", "🇸🇳", "Africa", 619.8),
        CurrencyInfo("XAF", "Central African CFA Franc", "FCFA", "🇨🇲", "Africa", 619.8),
        CurrencyInfo("BIF", "Burundian Franc", "FBu", "🇧🇮", "Africa", 2895.0),
        CurrencyInfo("CDF", "Congolese Franc", "FC", "🇨🇩", "Africa", 2845.0),
        CurrencyInfo("CVE", "Cape Verdean Escudo", "$", "🇨🇻", "Africa", 104.2),
        CurrencyInfo("DJF", "Djiboutian Franc", "Fdj", "🇩🇯", "Africa", 177.7),
        CurrencyInfo("ERN", "Eritrean Nakfa", "Nfk", "🇪🇷", "Africa", 15.0),
        CurrencyInfo("GMD", "Gambian Dalasi", "D", "🇬🇲", "Africa", 71.2),
        CurrencyInfo("GNF", "Guinean Franc", "FG", "🇬🇳", "Africa", 8610.0),
        CurrencyInfo("KMF", "Comorian Franc", "CF", "🇰🇲", "Africa", 465.0),
        CurrencyInfo("LRD", "Liberian Dollar", "L$", "🇱🇷", "Africa", 191.5),
        CurrencyInfo("LYD", "Libyan Dinar", "ل.د", "🇱🇾", "Africa", 4.86),
        CurrencyInfo("MGA", "Malagasy Ariary", "Ar", "🇲🇬", "Africa", 4645.0),
        CurrencyInfo("MRU", "Mauritanian Ouguiya", "UM", "🇲🇷", "Africa", 39.8),
        CurrencyInfo("SCR", "Seychellois Rupee", "₨", "🇸🇨", "Africa", 13.7),
        CurrencyInfo("SDG", "Sudanese Pound", "£", "🇸🇩", "Africa", 601.5),
        CurrencyInfo("SLE", "Sierra Leonean Leone", "Le", "🇸🇱", "Africa", 22.7),
        CurrencyInfo("SOS", "Somali Shilling", "Sh", "🇸🇴", "Africa", 571.0),
        CurrencyInfo("SSP", "South Sudanese Pound", "£", "🇸🇸", "Africa", 3450.0),
        CurrencyInfo("STN", "São Tomé & Príncipe Dobra", "Db", "🇸🇹", "Africa", 23.1),
        CurrencyInfo("ZWL", "Zimbabwe Gold / ZiG", "ZiG", "🇿🇼", "Africa", 25.4),

        // Middle East
        CurrencyInfo("AED", "UAE Dirham", "د.إ", "🇦🇪", "Middle East", 3.6725),
        CurrencyInfo("SAR", "Saudi Riyal", "﷼", "🇸🇦", "Middle East", 3.75),
        CurrencyInfo("QAR", "Qatari Riyal", "﷼", "🇶🇦", "Middle East", 3.64),
        CurrencyInfo("KWD", "Kuwaiti Dinar", "د.ك", "🇰🇼", "Middle East", 0.307),
        CurrencyInfo("BHD", "Bahraini Dinar", ".د.ب", "🇧🇭", "Middle East", 0.376),
        CurrencyInfo("OMR", "Omani Rial", "﷼", "🇴🇲", "Middle East", 0.3845),
        CurrencyInfo("JOD", "Jordanian Dinar", "د.ا", "🇯🇴", "Middle East", 0.709),
        CurrencyInfo("ILS", "Israeli New Shekel", "₪", "🇮🇱", "Middle East", 3.72),
        CurrencyInfo("TRY", "Turkish Lira", "₺", "🇹🇷", "Middle East", 34.55),
        CurrencyInfo("IQD", "Iraqi Dinar", "ع.د", "🇮🇶", "Middle East", 1310.0),
        CurrencyInfo("IRR", "Iranian Rial", "﷼", "🇮🇷", "Middle East", 42050.0),
        CurrencyInfo("LBP", "Lebanese Pound", "ل.ل", "🇱🇧", "Middle East", 89500.0),
        CurrencyInfo("SYP", "Syrian Pound", "£", "🇸🇾", "Middle East", 13000.0),
        CurrencyInfo("YER", "Yemeni Rial", "﷼", "🇾🇪", "Middle East", 250.2),

        // Asia-Pacific
        CurrencyInfo("INR", "Indian Rupee", "₹", "🇮🇳", "Asia-Pacific", 84.42),
        CurrencyInfo("SGD", "Singapore Dollar", "S$", "🇸🇬", "Asia-Pacific", 1.342),
        CurrencyInfo("HKD", "Hong Kong Dollar", "HK$", "🇭🇰", "Asia-Pacific", 7.78),
        CurrencyInfo("KRW", "South Korean Won", "₩", "🇰🇷", "Asia-Pacific", 1398.0),
        CurrencyInfo("TWD", "New Taiwan Dollar", "NT$", "🇹🇼", "Asia-Pacific", 32.5),
        CurrencyInfo("IDR", "Indonesian Rupiah", "Rp", "🇮🇩", "Asia-Pacific", 15890.0),
        CurrencyInfo("MYR", "Malaysian Ringgit", "RM", "🇲🇾", "Asia-Pacific", 4.46),
        CurrencyInfo("THB", "Thai Baht", "฿", "🇹🇭", "Asia-Pacific", 34.7),
        CurrencyInfo("PHP", "Philippine Peso", "₱", "🇵🇭", "Asia-Pacific", 58.9),
        CurrencyInfo("VND", "Vietnamese Dong", "₫", "🇻🇳", "Asia-Pacific", 25410.0),
        CurrencyInfo("PKR", "Pakistani Rupee", "₨", "🇵🇰", "Asia-Pacific", 277.8),
        CurrencyInfo("BDT", "Bangladeshi Taka", "৳", "🇧🇩", "Asia-Pacific", 119.5),
        CurrencyInfo("LKR", "Sri Lankan Rupee", "₨", "🇱🇰", "Asia-Pacific", 291.2),
        CurrencyInfo("NPR", "Nepalese Rupee", "₨", "🇳🇵", "Asia-Pacific", 135.1),
        CurrencyInfo("MMK", "Myanmar Kyat", "K", "🇲🇲", "Asia-Pacific", 2100.0),
        CurrencyInfo("KHR", "Cambodian Riel", "៛", "🇰🇭", "Asia-Pacific", 4065.0),
        CurrencyInfo("LAK", "Lao Kip", "₭", "🇱🇦", "Asia-Pacific", 21900.0),
        CurrencyInfo("BND", "Brunei Dollar", "B$", "🇧🇳", "Asia-Pacific", 1.342),
        CurrencyInfo("MOP", "Macanese Pataca", "MOP$", "🇲🇴", "Asia-Pacific", 8.01),
        CurrencyInfo("MNT", "Mongolian Tugrik", "₮", "🇲🇳", "Asia-Pacific", 3415.0),
        CurrencyInfo("AFN", "Afghan Afghani", "؋", "🇦🇫", "Asia-Pacific", 68.5),
        CurrencyInfo("KZT", "Kazakhstani Tenge", "₸", "🇰🇿", "Asia-Pacific", 495.0),
        CurrencyInfo("UZS", "Uzbekistani Som", "so'm", "🇺🇿", "Asia-Pacific", 12830.0),
        CurrencyInfo("KGS", "Kyrgystani Som", "с", "🇰🇬", "Asia-Pacific", 86.4),
        CurrencyInfo("TJS", "Tajikistani Somoni", "SM", "🇹🇯", "Asia-Pacific", 10.68),
        CurrencyInfo("TMT", "Turkmenistani Manat", "m", "🇹🇲", "Asia-Pacific", 3.5),
        CurrencyInfo("MVR", "Maldivian Rufiyaa", "Rf", "🇲🇻", "Asia-Pacific", 15.42),
        CurrencyInfo("BTN", "Bhutanese Ngultrum", "Nu.", "🇧🇹", "Asia-Pacific", 84.42),
        CurrencyInfo("FJD", "Fijian Dollar", "FJ$", "🇫🇯", "Oceania", 2.27),
        CurrencyInfo("PGK", "Papua New Guinean Kina", "K", "🇵🇬", "Oceania", 3.98),
        CurrencyInfo("SBD", "Solomon Islands Dollar", "SI$", "🇸🇧", "Oceania", 8.42),
        CurrencyInfo("TOP", "Tongan Paʻanga", "T$", "🇹🇴", "Oceania", 2.38),
        CurrencyInfo("VUV", "Vanuatu Vatu", "VT", "🇻🇺", "Oceania", 120.5),
        CurrencyInfo("WST", "Samoan Tala", "WS$", "🇼🇸", "Oceania", 2.78),
        CurrencyInfo("XPF", "CFP Franc", "₣", "🇵🇫", "Oceania", 112.8),

        // Europe (Non-Eurozone & Regional)
        CurrencyInfo("SEK", "Swedish Krona", "kr", "🇸🇪", "Europe", 10.95),
        CurrencyInfo("NOK", "Norwegian Krone", "kr", "🇳🇴", "Europe", 11.02),
        CurrencyInfo("DKK", "Danish Krone", "kr", "🇩🇰", "Europe", 7.05),
        CurrencyInfo("PLN", "Polish Zloty", "zł", "🇵🇱", "Europe", 4.10),
        CurrencyInfo("CZK", "Czech Koruna", "Kč", "🇨🇿", "Europe", 23.95),
        CurrencyInfo("HUF", "Hungarian Forint", "Ft", "🇭🇺", "Europe", 389.0),
        CurrencyInfo("RON", "Romanian Leu", "lei", "🇷🇴", "Europe", 4.70),
        CurrencyInfo("BGN", "Bulgarian Lev", "лв", "🇧🇬", "Europe", 1.85),
        CurrencyInfo("ISK", "Icelandic Króna", "kr", "🇮🇸", "Europe", 137.8),
        CurrencyInfo("RSD", "Serbian Dinar", "дин.", "🇷🇸", "Europe", 110.7),
        CurrencyInfo("BAM", "Bosnia-Herzegovina Mark", "KM", "🇧🇦", "Europe", 1.85),
        CurrencyInfo("MKD", "Macedonian Denar", "ден", "🇲🇰", "Europe", 58.2),
        CurrencyInfo("ALL", "Albanian Lek", "L", "🇦🇱", "Europe", 92.8),
        CurrencyInfo("MDL", "Moldovan Leu", "L", "🇲🇩", "Europe", 18.1),
        CurrencyInfo("UAH", "Ukrainian Hryvnia", "₴", "🇺🇦", "Europe", 41.35),
        CurrencyInfo("BYN", "Belarusian Ruble", "Br", "🇧🇾", "Europe", 3.27),
        CurrencyInfo("RUB", "Russian Ruble", "₽", "🇷🇺", "Europe", 102.5),
        CurrencyInfo("GEL", "Georgian Lari", "₾", "🇬🇪", "Europe", 2.73),
        CurrencyInfo("AMD", "Armenian Dram", "֏", "🇦🇲", "Europe", 389.0),
        CurrencyInfo("AZN", "Azerbaijani Manat", "₼", "🇦🇿", "Europe", 1.7),
        CurrencyInfo("GIP", "Gibraltar Pound", "£", "🇬🇮", "Europe", 0.788),
        CurrencyInfo("FKP", "Falkland Islands Pound", "£", "🇫🇰", "Americas", 0.788),
        CurrencyInfo("SHP", "Saint Helena Pound", "£", "🇸🇭", "Africa", 0.788),
        CurrencyInfo("GGP", "Guernsey Pound", "£", "🇬🇬", "Europe", 0.788),
        CurrencyInfo("JEP", "Jersey Pound", "£", "🇯🇪", "Europe", 0.788),
        CurrencyInfo("IMP", "Isle of Man Pound", "£", "🇮🇲", "Europe", 0.788),
        CurrencyInfo("FOK", "Faroese Króna", "kr", "🇫🇴", "Europe", 7.05),

        // Americas & Caribbean
        CurrencyInfo("MXN", "Mexican Peso", "MX$", "🇲🇽", "Americas", 20.38),
        CurrencyInfo("BRL", "Brazilian Real", "R$", "🇧🇷", "Americas", 5.81),
        CurrencyInfo("ARS", "Argentine Peso", "$", "🇦🇷", "Americas", 1005.0),
        CurrencyInfo("CLP", "Chilean Peso", "$", "🇨🇱", "Americas", 974.0),
        CurrencyInfo("COP", "Colombian Peso", "$", "🇨🇴", "Americas", 4410.0),
        CurrencyInfo("PEN", "Peruvian Sol", "S/", "🇵🇪", "Americas", 3.78),
        CurrencyInfo("UYU", "Uruguayan Peso", "\$U", "🇺🇾", "Americas", 42.6),
        CurrencyInfo("PYG", "Paraguayan Guarani", "₲", "🇵🇾", "Americas", 7810.0),
        CurrencyInfo("BOB", "Bolivian Boliviano", "Bs.", "🇧🇴", "Americas", 6.91),
        CurrencyInfo("VES", "Venezuelan Bolívar", "Bs.", "🇻🇪", "Americas", 46.5),
        CurrencyInfo("CRC", "Costa Rican Colón", "₡", "🇨🇷", "Americas", 509.0),
        CurrencyInfo("GTQ", "Guatemalan Quetzal", "Q", "🇬🇹", "Americas", 7.72),
        CurrencyInfo("HNL", "Honduran Lempira", "L", "🇭🇳", "Americas", 25.25),
        CurrencyInfo("NIO", "Nicaraguan Córdoba", "C$", "🇳🇮", "Americas", 36.8),
        CurrencyInfo("PAB", "Panamanian Balboa", "B/.", "🇵🇦", "Americas", 1.0),
        CurrencyInfo("DOP", "Dominican Peso", "RD$", "🇩🇴", "Americas", 60.2),
        CurrencyInfo("CUP", "Cuban Peso", "$", "🇨🇺", "Americas", 24.0),
        CurrencyInfo("JMD", "Jamaican Dollar", "J$", "🇯🇲", "Americas", 158.4),
        CurrencyInfo("TTD", "Trinidad & Tobago Dollar", "TT$", "🇹🇹", "Americas", 6.78),
        CurrencyInfo("BBD", "Barbadian Dollar", "Bds$", "🇧🇧", "Americas", 2.0),
        CurrencyInfo("BSD", "Bahamian Dollar", "B$", "🇧🇸", "Americas", 1.0),
        CurrencyInfo("BZD", "Belize Dollar", "BZ$", "🇧🇿", "Americas", 2.0),
        CurrencyInfo("HTG", "Haitian Gourde", "G", "🇭🇹", "Americas", 131.5),
        CurrencyInfo("GYD", "Guyanese Dollar", "G$", "🇬🇾", "Americas", 209.2),
        CurrencyInfo("SRD", "Surinamese Dollar", "$", "🇸🇷", "Americas", 35.1),
        CurrencyInfo("XCD", "East Caribbean Dollar", "EC$", "🇦🇬", "Americas", 2.7),
        CurrencyInfo("ANG", "Netherlands Antillean Guilder", "ƒ", "🇨🇼", "Americas", 1.79),
        CurrencyInfo("AWG", "Aruban Florin", "ƒ", "🇦🇼", "Americas", 1.79),
        CurrencyInfo("BMD", "Bermudian Dollar", "$", "🇧🇲", "Americas", 1.0),
        CurrencyInfo("KYD", "Cayman Islands Dollar", "$", "🇰🇾", "Americas", 0.833),

        // Supranational & Precious Metals / Commodities
        CurrencyInfo("XDR", "IMF Special Drawing Rights", "SDR", "🌐", "Global Reserve", 0.757),
        CurrencyInfo("XAU", "Gold (Troy Ounce)", "XAU", "🥇", "Commodities", 0.000379, isCommodity = true),
        CurrencyInfo("XAG", "Silver (Troy Ounce)", "XAG", "🥈", "Commodities", 0.0324, isCommodity = true),
        CurrencyInfo("XPT", "Platinum (Troy Ounce)", "XPT", "⚪", "Commodities", 0.00105, isCommodity = true),
        CurrencyInfo("XPD", "Palladium (Troy Ounce)", "XPD", "🔘", "Commodities", 0.00099, isCommodity = true)
    )

    private val byCode: Map<String, CurrencyInfo> = all.associateBy { it.code }

    val popularCodes = listOf("USD", "EUR", "GBP", "MWK", "ZAR", "KES", "NGN", "CNY", "JPY", "AED", "XAU")

    fun find(code: String): CurrencyInfo? = byCode[code.uppercase()]

    fun getOrFallback(code: String): CurrencyInfo {
        val upper = code.uppercase()
        return byCode[upper] ?: CurrencyInfo(
            code = upper,
            name = "$upper Currency",
            symbol = upper,
            flag = "🌐",
            region = "Global",
            baselineUsdRate = 1.0
        )
    }

    fun baselineRatesMap(): Map<String, Double> = all.associate { it.code to it.baselineUsdRate }
}
