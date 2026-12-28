package com.example.exspending.domain

/** Well-known category names used by seed / opening-balance logic. */
object SpecialCategories {
    const val OPENING_BALANCE = "Opening balance"

    /** Legacy Dutch name from earlier installs. */
    const val OPENING_BALANCE_LEGACY = "Beginsaldo"

    fun isOpeningBalance(name: String): Boolean =
        name == OPENING_BALANCE || name == OPENING_BALANCE_LEGACY
}
