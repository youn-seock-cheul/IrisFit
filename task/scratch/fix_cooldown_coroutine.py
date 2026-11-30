import re

filepath = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"
with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# Add missing import for launch
import_statement = "import kotlinx.coroutines.launch\n"
if "import kotlinx.coroutines.launch" not in text:
    text = text.replace("import kotlinx.coroutines.flow.asStateFlow", "import kotlinx.coroutines.flow.asStateFlow\n" + import_statement)

# Fix startCooldownTimer to just update StateFlow value. The caller should manage countdown or we use global scope (not recommended).
# Wait, a better way is to use a flow that emits values, but let's just fix the coroutine scope import.
old_timer = """    private var cooldownJob: kotlinx.coroutines.Job? = null

    private fun startCooldownTimer(initialSeconds: Long) {
        cooldownJob?.cancel()
        _cooldownSeconds.value = initialSeconds
        cooldownJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
            for (i in initialSeconds downTo 1L) {
                _cooldownSeconds.value = i
                kotlinx.coroutines.delay(1000L)
            }
            _cooldownSeconds.value = 0L
        }
    }"""

new_timer = """    private var cooldownJob: kotlinx.coroutines.Job? = null

    private fun startCooldownTimer(initialSeconds: Long) {
        cooldownJob?.cancel()
        _cooldownSeconds.value = initialSeconds
        cooldownJob = kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            for (i in initialSeconds downTo 1L) {
                _cooldownSeconds.value = i
                kotlinx.coroutines.delay(1000L)
            }
            _cooldownSeconds.value = 0L
        }
    }"""

text = text.replace(old_timer, new_timer)

# Finally fix the send function to also trigger timer
old_send_trigger = """        sentRecipientIdsToday.add(recipient)
        recordRecentFriend(recipient)
        _sentCheersCount.value = updatedSent
        _cooldownSeconds.value = 10L"""

new_send_trigger = """        sentRecipientIdsToday.add(recipient)
        recordRecentFriend(recipient)
        _sentCheersCount.value = updatedSent
        startCooldownTimer(10L)"""

if old_send_trigger in text:
    text = text.replace(old_send_trigger, new_send_trigger)

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Timer Fixed!")
