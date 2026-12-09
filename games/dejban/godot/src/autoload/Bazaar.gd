## پرداخت درون‌برنامه‌ای کافه‌بازار برای بسته‌های «ستاره».
##
## راه‌اندازی (پیشخان توسعه‌دهندگان کافه‌بازار — developers.cafebazaar.ir):
##   1. برنامه را انتخاب کنید و به «پرداخت درون‌برنامه‌ای» بروید.
##   2. سه محصول مصرف‌شدنی (Consumable) بسازید با این شناسه‌های دقیق:
##        stars_20  →  ۲۰ ستاره — ۱۰ هزار تومان
##        stars_80  →  ۸۰ ستاره — ۵۰ هزار تومان
##        stars_150 →  ۱۵۰ ستاره — ۱۰۰ هزار تومان
##   3. «کلید عمومی» برنامه را از همان صفحه کپی و در PUBLIC_KEY پایین جایگزین کنید.
##
## قوانین:
## - کلید عمومی سرّی نیست؛ مثل هر فروشگاه دیگری داخل APK قرار می‌گیرد.
## - اگر PUBLIC_KEY خالی باشد، خرید کاملاً غیرفعال است و هیچ پرداختی انجام نمی‌شود.
## - شناسه‌های بالا را می‌توانید به دلخواه عوض کنید؛ فقط باید با پنل بازار یکی باشند.
## - تحویل ستاره فقط در صورت خرید موفق است و هر خرید بلافاصله مصرف (consume) می‌شود
##   تا کاربر بتواند دوباره همان بسته را بخرد.
## - در راه‌اندازی بازی، خریدهای مصرف‌نشده قبلی (مثلاً پس از کرش) فقط مصرف می‌شوند و
##   هرگز دوباره ستاره نمی‌دهند.
extends Node

signal payment_finished(pack_id: String, success: bool, message: String)

const PUBLIC_KEY := "MIHNMA0GCSqGSIb3DQEBAQUAA4G7ADCBtwKBrwDNKYkWVrRKaICQumePvKzzy/WJEL7IRKWr7cQ3IKwS0L2AL0jtCR3z+VTijLQaLMcRPJc/t0DEnCR1g5fs5dO0QEgvgzs/CMcI581kG/+Rzi5tGsHpLnhxzKO/zCAKzmPYRsNOQVPwuVc8erX06pp6/9qFjIDOQ8C0pWwYNWBdZCulgs/PJm5zj/bYCGUTMJHymx00RhtF16+7Drjbk430Lwkwy/2ORPlQaenxAJUCAwEAAQ=="
const STAR_PACKS := {
	"stars_20": 20,
	"stars_80": 80,
	"stars_150": 150,
}

var _plugin = null
var _connected := false

func _ready() -> void:
	if not Engine.has_singleton("DezhbanBazaar"):
		return
	_plugin = Engine.get_singleton("DezhbanBazaar")
	_plugin.billing_status.connect(_on_billing_status)
	_plugin.purchase_result.connect(_on_purchase_result)
	_plugin.consume_result.connect(_on_consume_result)
	_plugin.inventory_result.connect(_on_inventory_result)
	if PUBLIC_KEY.strip_edges().is_empty():
		return
	_plugin.setup(PUBLIC_KEY.strip_edges(), true)
	# جاروی خریدهای مصرف‌نشده (بدون تحویل دوبارهٔ ستاره)
	_plugin.queryPurchases()

func _exit_tree() -> void:
	if _plugin != null:
		_plugin.disconnectBilling()

## True فقط وقتی هم پلاگین وجود دارد و هم کلید عمومی تنظیم شده است.
func is_available() -> bool:
	return _plugin != null and not PUBLIC_KEY.strip_edges().is_empty()

func stars_for_pack(pack_id: String) -> int:
	return int(STAR_PACKS.get(pack_id, 0))

## شروع خرید یک بستهٔ ستاره. اگر سرویس در دسترس نباشد false برمی‌گرداند.
func buy(pack_id: String) -> bool:
	if not is_available():
		return false
	if not STAR_PACKS.has(pack_id):
		push_error("Bazaar: بستهٔ ناشناختهٔ ستاره: %s" % pack_id)
		return false
	if not _connected:
		# تلاش دوباره برای اتصال (مثلاً اگر در _ready ناگهان قطع شده باشد)
		_plugin.setup(PUBLIC_KEY.strip_edges(), true)
		payment_finished.emit(pack_id, false, "هنوز به کافه‌بازار وصل نشده‌اید؛ چند ثانیه صبر کنید و دوباره بزنید")
		return false
	_plugin.purchase(pack_id)
	return true

func _on_billing_status(status: String) -> void:
	_connected = status == "connected"
	print("Bazaar billing: %s" % status)

func _on_purchase_result(product_id: String, status: String, purchase_token: String) -> void:
	match status:
		"success":
			var stars := stars_for_pack(product_id)
			if stars > 0:
				Game.add_stars(stars)
				payment_finished.emit(product_id, true, "خرید «%s ستاره» با موفقیت انجام شد — %s ستاره به حساب شما اضافه شد" % [Ui.fa(stars), Ui.fa(stars)])
			else:
				payment_finished.emit(product_id, true, "خرید انجام شد")
		"cancelled":
			payment_finished.emit(product_id, false, "خرید لغو شد")
		"not_connected":
			payment_finished.emit(product_id, false, "هنوز به کافه‌بازار وصل نشده‌اید؛ چند ثانیه صبر کنید و دوباره بزنید")
		_:
			payment_finished.emit(product_id, false, "خرید انجام نشد؛ لطفاً دوباره تلاش کنید")

func _on_consume_result(product_id: String, status: String) -> void:
	print("Bazaar consume (%s): %s" % [product_id, status])

func _on_inventory_result(json: String) -> void:
	var parsed = JSON.parse_string(json)
	if not (parsed is Array):
		return
	for entry in parsed:
		if not (entry is Dictionary):
			continue
		var product_id := String(entry.get("productId", ""))
		var token := String(entry.get("purchaseToken", ""))
		# فقط مصرف؛ هرگز دوباره ستاره تحویل نده.
		if STAR_PACKS.has(product_id) and not token.is_empty():
			_plugin.consume(product_id, token)
