import re

# 1. MainScreen.kt
path_ms = "app/src/production/kotlin/com/example/myapplication/ui/MainScreen.kt"
with open(path_ms, "r", encoding="utf-8") as f:
    text_ms = f.read()

# Add parameter to MainScreen
old_ms_def = """    onNavigateToPursuit: () -> Unit,
    onNavigateToPursuitMode: (Int) -> Unit = {},"""

new_ms_def = """    onNavigateToPursuit: () -> Unit,
    onNavigateToPursuitSelect: () -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},"""

text_ms = text_ms.replace(old_ms_def, new_ms_def)

# Update WellnessHomeTab call
old_wh_call = """                onNavigateToPursuit = {
                    if (sessionModel.entitlementManager.isSmoothPursuitUnlocked()) onNavigateToPursuitRandom() else showPaywall = true
                },"""

new_wh_call = """                onNavigateToPursuitSelect = {
                    if (sessionModel.entitlementManager.isSmoothPursuitUnlocked()) {
                        onNavigateToPursuitSelect()
                    } else showPaywall = true
                },"""

text_ms = text_ms.replace(old_wh_call, new_wh_call)

with open(path_ms, "w", encoding="utf-8") as out:
    out.write(text_ms)

# 2. HomeTab.kt
path_ht = "app/src/production/kotlin/com/example/myapplication/ui/HomeTab.kt"
with open(path_ht, "r", encoding="utf-8") as f:
    text_ht = f.read()

old_ht_def = """    onNavigateToGym: (Int) -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},
    onOpenPaywall: () -> Unit = {}"""

new_ht_def = """    onNavigateToGym: (Int) -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onNavigateToPursuitSelect: () -> Unit = {},
    onNavigateToPursuitMode: (Int) -> Unit = {},
    onOpenPaywall: () -> Unit = {}"""

text_ht = text_ht.replace(old_ht_def, new_ht_def)

# Remove showPursuitOrbitDialog state and dialog
text_ht = text_ht.replace('var showPursuitOrbitDialog by remember { mutableStateOf(false) }', '')

old_card_call = 'EyePedometerCard(sessionModel, { onNavigateToGym(0) }, { showPursuitOrbitDialog = true })'
new_card_call = 'EyePedometerCard(sessionModel, { onNavigateToGym(0) }, onNavigateToPursuitSelect)'
text_ht = text_ht.replace(old_card_call, new_card_call)

old_dialog_block = """    if (showPursuitOrbitDialog) {
        PursuitOrbitSelectDialog(
            sessionModel = sessionModel,
            onSelectMode = { chosenMode ->
                showPursuitOrbitDialog = false
                if (sessionModel.entitlementManager.isSmoothPursuitUnlocked()) {
                    onNavigateToPursuitMode(chosenMode)
                } else {
                    onOpenPaywall()
                }
            },
            onDismissRequest = { showPursuitOrbitDialog = false }
        )
    }"""
text_ht = text_ht.replace(old_dialog_block, '')

# Also update fatigue startup popup pursuit button
old_fatigue_btn = """                        Button(
                            onClick = {
                                showFatigueStartupDialog = false
                                showPursuitOrbitDialog = true
                            },"""

new_fatigue_btn = """                        Button(
                            onClick = {
                                showFatigueStartupDialog = false
                                onNavigateToPursuitSelect()
                            },"""
text_ht = text_ht.replace(old_fatigue_btn, new_fatigue_btn)

with open(path_ht, "w", encoding="utf-8") as out:
    out.write(text_ht)

# 3. MainActivity.kt
path_ma = "app/src/production/kotlin/com/example/myapplication/MainActivity.kt"
with open(path_ma, "r", encoding="utf-8") as f:
    text_ma = f.read()

import_target = "import com.example.myapplication.ui.MainScreen"
if "import com.example.myapplication.ui.PursuitOrbitSelectScreen" not in text_ma:
    text_ma = text_ma.replace(import_target, import_target + "\nimport com.example.myapplication.ui.PursuitOrbitSelectScreen")

old_main_call = """                            onNavigateToPursuit = {
                                pursuitModeIdx = (0..3).random()
                                currentScreen = "pursuit"
                            },"""

new_main_call = """                            onNavigateToPursuit = {
                                pursuitModeIdx = (0..3).random()
                                currentScreen = "pursuit"
                            },
                            onNavigateToPursuitSelect = {
                                currentScreen = "pursuit_orbit_select"
                            },"""

text_ma = text_ma.replace(old_main_call, new_main_call)

with open(path_ma, "w", encoding="utf-8") as out:
    out.write(text_ma)

print("Fullscreen Pursuit Orbit Select Navigation fixed successfully!")
