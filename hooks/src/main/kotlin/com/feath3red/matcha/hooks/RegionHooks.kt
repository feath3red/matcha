package com.feath3red.matcha.hooks

import android.annotation.SuppressLint
import android.telephony.TelephonyManager
import com.feath3red.matcha.locale
import com.feath3red.matcha.parameter
import com.feath3red.matcha.region
import com.feath3red.matcha.rewrite
import java.util.Locale

/** Stand-ins for the Android calls TikTok uses to find the region. Parameters match the originals. */
@SuppressLint("MissingPermission", "NewApi")
object RegionHooks {
    private val region get() = Matcha.config.region()
    // Android reports country codes in lower case.
    private val country get() = region?.code?.lowercase(Locale.ROOT)

    @JvmStatic fun getCountryIso(info: android.telephony.SubscriptionInfo): String? = country ?: info.countryIso

    @JvmStatic fun getSimCountryIso(phone: TelephonyManager): String? = country ?: phone.simCountryIso
    @JvmStatic fun getNetworkCountryIso(phone: TelephonyManager): String? = country ?: phone.networkCountryIso
    @JvmStatic fun getNetworkCountryIso(phone: TelephonyManager, slot: Int): String? = country ?: phone.getNetworkCountryIso(slot)
    @JvmStatic fun getSimOperator(phone: TelephonyManager): String? = region?.operator ?: phone.simOperator
    @JvmStatic fun getNetworkOperator(phone: TelephonyManager): String? = region?.operator ?: phone.networkOperator

    @JvmStatic fun getDefault(): Locale = Locale.getDefault().let { region?.locale(it) ?: it }
    @JvmStatic fun getDefault(category: Locale.Category): Locale =
        Locale.getDefault(category).let { region?.locale(it) ?: it }

    @JvmStatic fun url(url: String?): String? = url?.let { region?.rewrite(it) ?: it }
    @JvmStatic fun header(name: String?, value: String?): String? = name?.let { region?.parameter(it) } ?: value
}
