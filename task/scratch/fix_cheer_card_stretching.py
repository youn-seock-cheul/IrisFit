import re

filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# The card stretching is caused by something inside the Card.
# Let's inspect the SnowmanBuilderCanvas to see if we added a `weight(1f)` or `fillMaxHeight()`.
# Wait, look at this:
# SnowmanBuilderCanvas(progressStage = snowmanStage)
# Column(modifier = Modifier.weight(1f) ...)
# This is fine. It fills the rest of the row.

# Let's look at `CheerTab.kt` top column:
# Column(
#     modifier = modifier
#         .fillMaxSize()
#         .padding(20.dp)
#         .verticalScroll(scrollState),
#     verticalArrangement = Arrangement.spacedBy(16.dp)
# )

# The problem is `modifier = modifier.fillMaxSize()` on the Column inside a Scrollable area? No, that's standard.
# Is it `IrisCard`?
# `IrisCard` has `modifier = modifier.fillMaxWidth()` inside. No `fillMaxHeight()` there.

# Wait, the prompt says: "3D 눈사람 성장 카드가 커져서 아래까지 내려갔어요!!! 수정해욧"
# Did A developer add `Modifier.fillMaxSize()` or `Modifier.weight(1f)` to IrisCard?
# Let's check CARD 1 declaration:
#         IrisCard(
#             modifier = Modifier.pointerInput(Unit) {

# Let's check `IrisCard` definition in `IrisComponents.kt`
"""
@Composable
fun IrisCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ...
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(), ...
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(), ...
"""

# Wait, `SnowmanBuilderCanvas.kt` has:
# Box(
#     modifier = modifier.size(108.dp),
#     contentAlignment = Alignment.Center
# ) {
#     Canvas(modifier = Modifier.size(100.dp)) {

# If `SnowmanBuilderCanvas` does not have `fillMaxHeight`, what could make CARD 1 stretch down?
# Ah! In `SnowmanBuilderCanvas.kt`:
# Box(
#     modifier = modifier
#         .size(108.dp)
#         .clickable(...)
# Let's check `SnowmanBuilderCanvas.kt` modifier usage.

# Wait, let's look at `CheerTab.kt` Row 2:
"""
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
"""

# What if it's not Card 1 that's stretching, but Card 1 is just pushed down?
# Let's remove ANY `weight(1f)` from `CheerTab.kt` Card 1.
# Oh, `Column(modifier = Modifier.weight(1f))` in Card 1:
"""
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
"""
# `Row` with `Modifier.weight(1f)` inside a `Column`? No, it's a `Column` inside a `Row`. That's completely fine.

# Let's check if there is an unclosed brace or a missing `Modifier.wrapContentHeight()`.

# Actually, CPO says: "원인 즉시 수정: 3D 눈사람 성장 카드 컨테이너 또는 내부 Column/Spacer에 잘못 들어간 fillMaxHeight(), weight(1f), 또는 과도한 height 설정을 제거하고, 콘텐츠 크기만큼만 높이를 차지(wrapContentHeight)하도록 즉시 복구해 주세요."

# Let's explicitly add `wrapContentHeight()` to the IrisCard in CheerTab.kt.

target_card1 = """        // CARD 1: [눈사람 성장 카드]
        // =========================================================================
        IrisCard(
            modifier = Modifier.pointerInput(Unit) {"""

replacement_card1 = """        // CARD 1: [눈사람 성장 카드]
        // =========================================================================
        IrisCard(
            modifier = Modifier.wrapContentHeight().pointerInput(Unit) {"""

text = text.replace(target_card1, replacement_card1)

# Also let's check `CheerSendModalDialog.kt` just in case.

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Applied wrapContentHeight to Card 1!")
