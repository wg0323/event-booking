package com.evenro.eventbooking.core.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.evenro.eventbooking.R

/** 活动分类（与 docs/phase1-api-contract.md 的 categoryCode 一致）。 */
enum class EventCategory(
    val code: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    @DrawableRes val imageRes: Int,
) {
    MUSIC("MUSIC", R.string.category_music, R.drawable.ic_music_note, R.drawable.event_music_festival),
    ART("ART", R.string.category_art, R.drawable.ic_palette, R.drawable.event_art_exhibition),
    TECH("TECH", R.string.category_tech, R.drawable.ic_event_fill, R.drawable.event_tech_conference),
    SPORTS("SPORTS", R.string.category_sports, R.drawable.ic_sports_basketball, R.drawable.event_basketball),
    FOOD("FOOD", R.string.category_food, R.drawable.ic_restaurant, R.drawable.event_food_market),
    DESIGN("DESIGN", R.string.category_design, R.drawable.ic_design_services, R.drawable.event_design_meetup),
    ;

    companion object {
        /** 兴趣选择页 6 宫格顺序：设计、音乐、艺术、运动、美食、科技。 */
        val interestOrder: List<EventCategory> = listOf(DESIGN, MUSIC, ART, SPORTS, FOOD, TECH)

        fun fromCode(code: String?): EventCategory? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }

        @StringRes
        fun labelResOf(code: String?): Int = fromCode(code)?.labelRes ?: R.string.category_other

        @DrawableRes
        fun iconResOf(code: String?): Int = fromCode(code)?.iconRes ?: R.drawable.ic_event_fill

        @DrawableRes
        fun imageResOf(code: String?): Int = fromCode(code)?.imageRes ?: R.drawable.event_design_meetup

        fun codesOf(codes: Collection<String>): List<String> =
            codes.mapNotNull { fromCode(it)?.code }.distinct()
    }
}

data class CityOption(
    val code: String,
    @StringRes val nameRes: Int,
    val pinyin: String,
    val countryCode: String = "CN",
)

data class CountryOption(
    val code: String,
    @StringRes val nameRes: Int,
)

/** 分类 / 城市 / 国家 常量（15 个城市、12 个常用国家或地区）。 */
object CatalogOptions {
    const val DEFAULT_COUNTRY = "CN"
    const val DEFAULT_CITY = "310000"

    val cities: List<CityOption> = listOf(
        CityOption("310000", R.string.city_shanghai, "shanghai"),
        CityOption("110000", R.string.city_beijing, "beijing"),
        CityOption("440300", R.string.city_shenzhen, "shenzhen"),
        CityOption("440100", R.string.city_guangzhou, "guangzhou"),
        CityOption("330100", R.string.city_hangzhou, "hangzhou"),
        CityOption("510100", R.string.city_chengdu, "chengdu"),
        CityOption("420100", R.string.city_wuhan, "wuhan"),
        CityOption("320100", R.string.city_nanjing, "nanjing"),
        CityOption("610100", R.string.city_xian, "xian"),
        CityOption("500000", R.string.city_chongqing, "chongqing"),
        CityOption("320500", R.string.city_suzhou, "suzhou"),
        CityOption("430100", R.string.city_changsha, "changsha"),
        CityOption("350200", R.string.city_xiamen, "xiamen"),
        CityOption("120000", R.string.city_tianjin, "tianjin"),
        CityOption("370200", R.string.city_qingdao, "qingdao"),
    )

    val cityCodes: Set<String> = cities.map { it.code }.toSet()

    val countries: List<CountryOption> = listOf(
        CountryOption("CN", R.string.country_cn),
        CountryOption("HK", R.string.country_hk),
        CountryOption("MO", R.string.country_mo),
        CountryOption("TW", R.string.country_tw),
        CountryOption("SG", R.string.country_sg),
        CountryOption("MY", R.string.country_my),
        CountryOption("JP", R.string.country_jp),
        CountryOption("KR", R.string.country_kr),
        CountryOption("US", R.string.country_us),
        CountryOption("GB", R.string.country_gb),
        CountryOption("AU", R.string.country_au),
        CountryOption("CA", R.string.country_ca),
    )

    val countryCodes: Set<String> = countries.map { it.code }.toSet()

    fun findCity(code: String?): CityOption? = cities.firstOrNull { it.code == code }

    fun findCountry(code: String?): CountryOption? = countries.firstOrNull { it.code == code }

    fun countryCodeForCity(cityCode: String?): String = findCity(cityCode)?.countryCode ?: DEFAULT_COUNTRY

    /** 城市搜索：中文名由调用方传入；此处按拼音/代码匹配。 */
    fun filterCitiesByPinyin(keyword: String): List<CityOption> {
        val q = keyword.trim().lowercase()
        if (q.isEmpty()) return cities
        return cities.filter { it.pinyin.contains(q) || it.code.contains(q) }
    }
}
