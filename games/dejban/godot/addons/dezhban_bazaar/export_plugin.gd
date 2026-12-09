@tool
extends EditorPlugin

# Godot v2 Android plugin registrar for DezhbanBazaar (Cafe Bazaar IAB).
#
# The AAR binaries are NOT committed to git — CI builds them from
# games/dejban/android/dezhban-bazaar (vendored Poolakey + DezhbanBazaar) and
# copies them into this addon's bin/ directory before the export (see
# .github/workflows/dejban-godot-verify.yml). Both AARs are required:
# DezhbanBazaar is the Godot plugin init class; poolakey carries the billing
# code and the BillingReceiver.
var export_plugin : AndroidExportPlugin

func _enter_tree():
	export_plugin = AndroidExportPlugin.new()
	add_export_plugin(export_plugin)

func _exit_tree():
	remove_export_plugin(export_plugin)
	export_plugin = null

class AndroidExportPlugin extends EditorExportPlugin:
	var _plugin_name = "dezhban_bazaar"

	func _supports_platform(platform):
		if platform is EditorExportPlatformAndroid:
			return true
		return false

	func _get_android_libraries(platform, debug):
		if debug:
			return PackedStringArray([
				"dezhban_bazaar/bin/debug/poolakey-debug.aar",
				"dezhban_bazaar/bin/debug/DezhbanBazaar-debug.aar",
			])
		return PackedStringArray([
			"dezhban_bazaar/bin/release/poolakey-release.aar",
			"dezhban_bazaar/bin/release/DezhbanBazaar-release.aar",
		])

	func _get_name():
		return _plugin_name
