package com.gf2227.dezhban.bazaar

import androidx.fragment.app.FragmentActivity
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.request.PurchaseRequest
import org.json.JSONArray
import org.json.JSONObject
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot

/**
 * Dezhban (دژبان) — Cafe Bazaar In-App Billing bridge for Godot 4.3.
 *
 * GDScript talks to this plugin as an Engine singleton named "DezhbanBazaar":
 *
 *   var plugin = Engine.get_singleton("DezhbanBazaar")
 *   plugin.setup(BAZAAR_PUBLIC_KEY, true)
 *   plugin.purchase("stars_20")
 *
 * Signals emitted (all string payloads, UTF-8):
 *  - billing_status(status)            "connected" | "disconnected" | "failed"
 *  - purchase_result(productId, status, purchaseToken)
 *        status: "success" | "cancelled" | "failed" | "failed_to_begin"
 *              | "not_connected" | "unavailable"
 *  - consume_result(productId, status) "success" | "failed" | "unavailable"
 *  - inventory_result(json)            JSONArray of {productId, purchaseToken, orderId}
 *
 * Auto-consume: when setup(..., autoConsume = true) (recommended for the
 * consumable star packs), a successful purchase is consumed inside the
 * purchase callback so the product stays re-purchasable. Star delivery is
 * driven by purchase_result("success") only, so there is exactly one grant
 * point; the startup inventory sweep (queryPurchases) consumes leftovers
 * silently and never re-grants stars.
 */
class DezhbanBazaar(godot: Godot) : GodotPlugin(godot) {

    private var payment: Payment? = null
    private var connection: Connection? = null
    private var autoConsume = true

    override fun getPluginName(): String = BuildConfig.GODOT_PLUGIN_NAME

    override fun getPluginSignals(): Set<SignalInfo> = linkedSetOf(
        SignalInfo("billing_status", String::class.java),
        SignalInfo("purchase_result", String::class.java, String::class.java, String::class.java),
        SignalInfo("consume_result", String::class.java, String::class.java),
        SignalInfo("inventory_result", String::class.java),
    )

    /**
     * Connect to Bazaar's billing service. Must be called before any other
     * function. `rsaPublicKey` is the app's public key from the Bazaar
     * developer panel (پیشخان → برنامه → پرداخت درون‌برنامه‌ای); it is not a
     * secret and is shipped inside the APK like any store billing key.
     */
    @UsedByGodot
    fun setup(rsaPublicKey: String, autoConsumePurchases: Boolean) {
        if (connection != null) {
            // Already set up — nothing to do.
            return
        }
        val context = getGodot().getActivity()
        if (context == null) {
            emitSignal("billing_status", "failed")
            return
        }
        autoConsume = autoConsumePurchases
        if (rsaPublicKey.isBlank()) {
            emitSignal("billing_status", "failed")
            return
        }
        val instance = Payment(
            context = context,
            config = PaymentConfiguration(
                localSecurityCheck = SecurityCheck.Enable(rsaPublicKey),
                shouldSupportSubscription = false,
            ),
        )
        payment = instance
        connection = instance.connect {
            connectionSucceed {
                emitSignal("billing_status", "connected")
            }
            connectionFailed {
                emitSignal("billing_status", "failed")
            }
            disconnected {
                emitSignal("billing_status", "disconnected")
            }
        }
    }

    /** Start the purchase flow for a consumable in-app product (a star pack). */
    @UsedByGodot
    fun purchase(productId: String) {
        val instance = payment
        if (instance == null) {
            emitSignal("purchase_result", productId, "unavailable", "")
            return
        }
        if (connection?.getState() != ConnectionState.Connected) {
            emitSignal("purchase_result", productId, "not_connected", "")
            return
        }
        val activity = getGodot().getActivity() as? FragmentActivity
        if (activity == null) {
            emitSignal("purchase_result", productId, "unavailable", "")
            return
        }
        instance.purchaseProduct(
            registry = activity.activityResultRegistry,
            request = PurchaseRequest(productId = productId, payload = "dezhban"),
        ) {
            purchaseFlowBegan {
                // No-op: the purchase UI is shown by Bazaar itself.
            }
            failedToBeginFlow {
                emitSignal("purchase_result", productId, "failed_to_begin", "")
            }
            purchaseSucceed { info: PurchaseInfo ->
                emitSignal("purchase_result", info.productId, "success", info.purchaseToken)
                if (autoConsume) {
                    consumeInternal(info.productId, info.purchaseToken)
                }
            }
            purchaseCanceled {
                emitSignal("purchase_result", productId, "cancelled", "")
            }
            purchaseFailed {
                emitSignal("purchase_result", productId, "failed", "")
            }
        }
    }

    /** Consume a purchased (consumable) product on demand. */
    @UsedByGodot
    fun consume(productId: String, purchaseToken: String) {
        consumeInternal(productId, purchaseToken)
    }

    /**
     * Query unconsumed purchases. Used at startup to sweep leftovers from a
     * previous run that crashed between purchase and consume. Results are
     * reported via inventory_result(json) and must only be consumed — never
     * re-granted.
     */
    @UsedByGodot
    fun queryPurchases() {
        val instance = payment
        if (instance == null) {
            emitSignal("inventory_result", "[]")
            return
        }
        instance.getPurchasedProducts {
            querySucceed { infos ->
                val array = JSONArray()
                for (info in infos) {
                    val entry = JSONObject()
                    entry.put("productId", info.productId)
                    entry.put("purchaseToken", info.purchaseToken)
                    entry.put("orderId", info.orderId)
                    array.put(entry)
                }
                emitSignal("inventory_result", array.toString())
            }
            queryFailed {
                emitSignal("inventory_result", "[]")
            }
        }
    }

    /** True once setup() has been called (regardless of connection result). */
    @UsedByGodot
    fun isConfigured(): Boolean = payment != null

    /** Disconnect from the billing service (called when the app exits). */
    @UsedByGodot
    fun disconnectBilling() {
        connection?.disconnect()
        connection = null
        payment = null
    }

    private fun consumeInternal(productId: String, purchaseToken: String) {
        val instance = payment
        if (instance == null || purchaseToken.isEmpty()) {
            emitSignal("consume_result", productId, "unavailable")
            return
        }
        instance.consumeProduct(purchaseToken) {
            consumeSucceed {
                emitSignal("consume_result", productId, "success")
            }
            consumeFailed {
                emitSignal("consume_result", productId, "failed")
            }
        }
    }
}
