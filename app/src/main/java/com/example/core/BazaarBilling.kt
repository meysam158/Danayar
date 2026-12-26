package com.example.core

import android.content.Context
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.BuildConfig
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.request.PurchaseRequest
import java.lang.ref.WeakReference

/**
 * Cafe Bazaar subscriptions. Product ids in the Bazaar panel must be
 * danayar_vip_monthly, danayar_vip_quarterly, danayar_vip_semiannual,
 * danayar_vip_annual and danayar_family_vip.
 */
object BazaarBilling {
    var isVip by mutableStateOf(false)
        private set

    private const val PREFS = "bazaar_billing"
    private const val KEY_VIP = "vip"

    private var host = WeakReference<ComponentActivity>(null)

    private fun productId(planId: String) = "danayar_" + planId.lowercase()

    private fun payment(context: Context) = Payment(
        context = context.applicationContext,
        config = PaymentConfiguration(
            localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = BuildConfig.BAZAAR_RSA_KEY)
        )
    )

    private fun toast(context: Context, message: String) =
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    private fun save(context: Context, value: Boolean) {
        isVip = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_VIP, value).apply()
    }

    /** Restores the cached state, then asks Bazaar which subscriptions are active. */
    fun refresh(context: ComponentActivity) {
        host = WeakReference(context)
        if (BuildConfig.BAZAAR_RSA_KEY.isBlank()) return
        isVip = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_VIP, false)
        val app = context.applicationContext
        val store = payment(app)
        store.connect {
            connectionSucceed {
                store.getSubscribedProducts {
                    // A failed query keeps the cached state, so offline users keep access.
                    querySucceed { list ->
                        save(app, list.any { it.productId.startsWith("danayar_") })
                    }
                }
            }
        }
    }

    fun subscribe(planId: String) {
        val activity = host.get() ?: return
        if (BuildConfig.BAZAAR_RSA_KEY.isBlank()) {
            toast(activity, "پرداخت هنوز فعال نشده است.")
            return
        }
        val store = payment(activity)
        val id = productId(planId)
        store.connect {
            connectionSucceed {
                store.subscribeProduct(activity.activityResultRegistry, PurchaseRequest(productId = id, payload = id)) {
                    purchaseSucceed {
                        save(activity.applicationContext, true)
                        toast(activity, "اشتراک VIP فعال شد.")
                    }
                    purchaseCanceled { toast(activity, "پرداخت لغو شد.") }
                    purchaseFailed { toast(activity, "پرداخت ناموفق بود.") }
                    failedToBeginFlow { toast(activity, "صفحه پرداخت باز نشد.") }
                }
            }
            connectionFailed { toast(activity, "اتصال به بازار برقرار نشد. بازار را نصب و وارد حساب شوید.") }
        }
    }
}
