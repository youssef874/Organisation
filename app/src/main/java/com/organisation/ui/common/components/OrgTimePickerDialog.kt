package com.organisation.ui.common.components

import android.text.format.DateFormat
import androidx.compose.animation.core.spring
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.theme.OrganisationTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Test tags owned by [OrgTimePickerDialog] and applied inside it, so tests
 * address its nodes through these constants instead of duplicated strings.
 */
object OrgTimePickerDialogTestTags {
    const val DIALOG = "orgTimePickerDialog"
    const val CONFIRM_BUTTON = "orgTimePickerConfirmButton"
    const val DISMISS_BUTTON = "orgTimePickerDismissButton"
    const val HOUR_WHEEL = "orgTimePickerHourWheel"
    const val MINUTE_WHEEL = "orgTimePickerMinuteWheel"
    const val PERIOD_WHEEL = "orgTimePickerPeriodWheel"
}

internal enum class PickerPeriod { AM, PM }

private val WheelItemHeight = 44.dp
private const val WheelVisibleItemCount = 5
private val PickerDialogWidth = 340.dp

private fun minuteOfDay(time: LocalTime): Int = time.hour * 60 + time.minute

private fun pickerBoundsMinutes(minTime: LocalTime?, maxTime: LocalTime?): IntRange {
    val lo = minTime?.let(::minuteOfDay) ?: 0
    val hi = maxTime?.let(::minuteOfDay) ?: 1439
    require(lo <= hi) { "OrgTimePickerDialog: minTime ($minTime) must not be after maxTime ($maxTime)" }
    return lo..hi
}

internal fun pickerPeriodOf(hourOfDay: Int): PickerPeriod =
    if (hourOfDay >= 12) PickerPeriod.PM else PickerPeriod.AM

internal fun pickerDisplayHour(hourOfDay: Int): Int =
    (hourOfDay % 12).let { if (it == 0) 12 else it }

internal fun pickerHourOfDay(displayHour: Int, period: PickerPeriod): Int {
    require(displayHour in 1..12) { "displayHour must be in 1..12, was $displayHour" }
    return when (period) {
        PickerPeriod.AM -> if (displayHour == 12) 0 else displayHour
        PickerPeriod.PM -> if (displayHour == 12) 12 else displayHour + 12
    }
}

internal fun pickerSelectablePeriods(minTime: LocalTime?, maxTime: LocalTime?): List<PickerPeriod> =
    pickerBoundsMinutes(minTime, maxTime)
        .map { pickerPeriodOf(it / 60) }
        .distinct()

internal fun pickerSelectableHours24(minTime: LocalTime?, maxTime: LocalTime?): List<Int> =
    pickerBoundsMinutes(minTime, maxTime)
        .map { it / 60 }
        .distinct()

internal fun pickerSelectableDisplayHours(
    minTime: LocalTime?,
    maxTime: LocalTime?,
    period: PickerPeriod,
): List<Int> =
    pickerBoundsMinutes(minTime, maxTime)
        .filter { pickerPeriodOf(it / 60) == period }
        .map { pickerDisplayHour(it / 60) }
        .distinct()

internal fun pickerSelectableMinutes(
    minTime: LocalTime?,
    maxTime: LocalTime?,
    hourOfDay: Int,
): List<Int> =
    pickerBoundsMinutes(minTime, maxTime)
        .filter { it / 60 == hourOfDay }
        .map { it % 60 }
        .distinct()

/** Closest option to [value]; ties resolve to the smaller option. */
internal fun pickerClosestSelectable(value: Int, options: List<Int>): Int {
    require(options.isNotEmpty()) { "OrgTimePickerDialog: cannot pick from empty options" }
    return options.minWithOrNull(compareBy({ kotlin.math.abs(it - value) }, { it }))!!
}

/** The given time truncated to whole minutes and coerced into the inclusive bounds. */
internal fun pickerCoerceTime(time: LocalTime, minTime: LocalTime?, maxTime: LocalTime?): LocalTime {
    val bounds = pickerBoundsMinutes(minTime, maxTime)
    val coerced = minuteOfDay(time).coerceIn(bounds.first, bounds.last)
    return LocalTime.of(coerced / 60, coerced % 60)
}

/**
 * A wheel time picker dialog with caller-configured inclusive bounds.
 *
 * Only times inside `[minTime, maxTime]` can ever be selected: each wheel
 * contains just the values that can participate in a valid time given the
 * other wheels' current selections, and changing a wheel repairs dependent
 * wheels to their closest selectable value. The selection is therefore
 * always valid and Confirm is always enabled.
 *
 * @param title dialog title, owned by the caller.
 * @param initialTime initially selected time (coerced into the bounds).
 * @param minTime inclusive lower bound, or null for 00:00.
 * @param maxTime inclusive upper bound, or null for 23:59.
 * @param is24Hour 24-hour clocks; null follows the device setting.
 * @param onConfirm called once with the selected whole-minute time.
 * @param onDismiss called when the dialog is dismissed without confirming.
 */
@Composable
fun OrgTimePickerDialog(
    modifier: Modifier = Modifier,
    title: String,
    initialTime: LocalTime,
    minTime: LocalTime? = null,
    maxTime: LocalTime? = null,
    is24Hour: Boolean? = null,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resolvedIs24Hour = is24Hour ?: DateFormat.is24HourFormat(context)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            OrgTimePickerDialogContent(
                modifier = Modifier.padding(24.dp),
                title = title,
                initialTime = initialTime,
                minTime = minTime,
                maxTime = maxTime,
                is24Hour = resolvedIs24Hour,
                onConfirm = onConfirm,
                onDismiss = onDismiss,
            )
        }
    }
}

/**
 * Dialog body, split out so previews can render it (a [Dialog] window does
 * not render in the preview renderer).
 */
@Composable
internal fun OrgTimePickerDialogContent(
    modifier: Modifier = Modifier,
    title: String,
    initialTime: LocalTime,
    minTime: LocalTime? = null,
    maxTime: LocalTime? = null,
    is24Hour: Boolean,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val coercedInitial = remember(initialTime, minTime, maxTime) {
        pickerCoerceTime(initialTime, minTime, maxTime)
    }

    val periods = remember(minTime, maxTime) { pickerSelectablePeriods(minTime, maxTime) }
    val hours24 = remember(minTime, maxTime) { pickerSelectableHours24(minTime, maxTime) }

    var isPm by rememberSaveable(coercedInitial) {
        mutableStateOf(pickerPeriodOf(coercedInitial.hour) == PickerPeriod.PM)
    }
    var hourOfDay by rememberSaveable(coercedInitial) {
        mutableIntStateOf(coercedInitial.hour)
    }
    var minute by rememberSaveable(coercedInitial) {
        mutableIntStateOf(coercedInitial.minute)
    }

    val currentPeriod = if (isPm) PickerPeriod.PM else PickerPeriod.AM
    val displayHours = remember(minTime, maxTime, currentPeriod) {
        pickerSelectableDisplayHours(minTime, maxTime, currentPeriod)
    }
    val minutes = remember(minTime, maxTime, hourOfDay) {
        pickerSelectableMinutes(minTime, maxTime, hourOfDay)
    }

    fun repairMinute() {
        minute = pickerClosestSelectable(
            value = minute,
            options = pickerSelectableMinutes(minTime, maxTime, hourOfDay),
        )
    }

    fun onPeriodSettled(period: PickerPeriod) {
        if (period == currentPeriod) return
        val displayOptions = pickerSelectableDisplayHours(minTime, maxTime, period)
        val chosenDisplay = pickerClosestSelectable(pickerDisplayHour(hourOfDay), displayOptions)
        isPm = period == PickerPeriod.PM
        hourOfDay = pickerHourOfDay(chosenDisplay, period)
        repairMinute()
    }

    fun onHour24Settled(hour: Int) {
        hourOfDay = hour
        repairMinute()
    }

    fun onDisplayHourSettled(displayHour: Int) {
        hourOfDay = pickerHourOfDay(displayHour, currentPeriod)
        repairMinute()
    }

    val periodFormatter = remember { DateTimeFormatter.ofPattern("a", Locale.getDefault()) }
    val amText = remember(periodFormatter) { periodFormatter.format(LocalTime.of(0, 0)) }
    val pmText = remember(periodFormatter) { periodFormatter.format(LocalTime.of(12, 0)) }

    val hourLabel = stringResource(R.string.hour_label)
    val minuteLabel = stringResource(R.string.minute_label)
    val periodLabel = stringResource(R.string.am_pm_label)

    Column(
        modifier = modifier
            .widthIn(max = PickerDialogWidth)
            .testTag(OrgTimePickerDialogTestTags.DIALOG),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WheelItemHeight * WheelVisibleItemCount),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(WheelItemHeight)
                    .background(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                    )
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Hour first, then minute, then AM/PM to match the "hh:mm a" chips.
                TimeWheelColumn(
                    label = hourLabel,
                    items = (if (is24Hour) hours24 else displayHours).map { it.toString().padStart(2, '0') },
                    selectedIndex = (if (is24Hour) hours24 else displayHours)
                        .indexOf(if (is24Hour) hourOfDay else pickerDisplayHour(hourOfDay))
                        .coerceAtLeast(0),
                    onItemSettled = { index ->
                        if (is24Hour) {
                            hours24.getOrNull(index)?.let(::onHour24Settled)
                        } else {
                            displayHours.getOrNull(index)?.let(::onDisplayHourSettled)
                        }
                    },
                    wheelTestTag = OrgTimePickerDialogTestTags.HOUR_WHEEL,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(16.dp),
                )
                TimeWheelColumn(
                    label = minuteLabel,
                    items = minutes.map { it.toString().padStart(2, '0') },
                    selectedIndex = minutes.indexOf(minute).coerceAtLeast(0),
                    onItemSettled = { index -> minutes.getOrNull(index)?.let { minute = it } },
                    wheelTestTag = OrgTimePickerDialogTestTags.MINUTE_WHEEL,
                    modifier = Modifier.weight(1f),
                )
                if (!is24Hour) {
                    TimeWheelColumn(
                        label = periodLabel,
                        items = periods.map { if (it == PickerPeriod.AM) amText else pmText },
                        selectedIndex = periods.indexOf(currentPeriod).coerceAtLeast(0),
                        onItemSettled = { index -> periods.getOrNull(index)?.let(::onPeriodSettled) },
                        wheelTestTag = OrgTimePickerDialogTestTags.PERIOD_WHEEL,
                        modifier = Modifier.weight(0.85f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(OrgTimePickerDialogTestTags.DISMISS_BUTTON),
            ) {
                Text(text = stringResource(R.string.cancel_label))
            }
            TextButton(
                onClick = { onConfirm(LocalTime.of(hourOfDay, minute)) },
                modifier = Modifier.testTag(OrgTimePickerDialogTestTags.CONFIRM_BUTTON),
            ) {
                Text(text = stringResource(R.string.confirm_label))
            }
        }
    }
}

/**
 * One wheel column: a snap‑scrolling list of preformatted labels with the
 * centered item treated as selected, tap‑to‑center, edge fading, and
 * previous/next accessibility actions.
 */
@Composable
private fun TimeWheelColumn(
    label: String,
    items: List<String>,
    selectedIndex: Int,
    onItemSettled: (Int) -> Unit,
    wheelTestTag: String,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val density = LocalDensity.current
    val itemHeightPx = remember(density) { with(density) { WheelItemHeight.toPx() } }
    val haptics = LocalHapticFeedback.current

    val settledCallback by rememberUpdatedState(onItemSettled)
    val scrollScope = rememberCoroutineScope()
    var lastSettledIndex by remember(items) { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex, items) {
        if (listState.firstVisibleItemIndex != selectedIndex) {
            listState.animateScrollToItem(selectedIndex)
        }
    }
    LaunchedEffect(selectedIndex, items) {
        if (listState.centeredItemIndex(itemHeightPx) != selectedIndex) {
            listState.animateScrollToItem(selectedIndex)
        }
    }
    LaunchedEffect(listState, items) {
        var sawScrolling = false
        snapshotFlow { listState.isScrollInProgress to listState.centeredItemIndex(itemHeightPx) }
            .distinctUntilChanged()
            .collect { (scrolling, index) ->
                if (scrolling) {
                    sawScrolling = true
                } else if (
                    sawScrolling &&
                    index in items.indices &&
                    index != lastSettledIndex &&
                    index != selectedIndex
                ) {
                    sawScrolling = false
                    lastSettledIndex = index
                    haptics.performHapticFeedback(
                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick
                    )
                    settledCallback(index)
                }
            }
    }

    val centeredIndex by remember(listState, itemHeightPx) {
        derivedStateOf { listState.centeredItemIndex(itemHeightPx) }
    }

    val snapProvider = remember(listState) {
        SnapLayoutInfoProvider(listState, SnapPosition.Center)
    }
    val decaySpec = rememberSplineBasedDecay<Float>()
    val flingBehavior = remember(listState, snapProvider, decaySpec) {
        snapFlingBehavior(snapProvider, decaySpec, spring<Float>())
    }

    val previousLabel = stringResource(R.string.select_previous_value_label)
    val nextLabel = stringResource(R.string.select_next_value_label)

    Box(
        modifier = modifier
            .testTag(wheelTestTag)
            .focusable()
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(previousLabel) {
                        if (selectedIndex > 0) {
                            settledCallback(selectedIndex - 1)
                            true
                        } else {
                            false
                        }
                    },
                    CustomAccessibilityAction(nextLabel) {
                        if (selectedIndex < items.lastIndex) {
                            settledCallback(selectedIndex + 1)
                            true
                        } else {
                            false
                        }
                    },
                )
            },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = WheelItemHeight * (WheelVisibleItemCount / 2)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            itemsIndexed(items) { index, text ->
                val isCentered = index == centeredIndex
                Box(
                    modifier = Modifier
                        .height(WheelItemHeight)
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            selected = isCentered
                            contentDescription = "$label $text"
                        }
                        .clickable {
                            scrollScope.launch { listState.animateScrollToItem(index) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        style = if (isCentered) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        fontWeight = if (isCentered) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isCentered) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        val fadeColor = MaterialTheme.colorScheme.surface
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(WheelItemHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(fadeColor, Color.Transparent),
                        startY = 0f,
                        endY = itemHeightPx,
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(WheelItemHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, fadeColor),
                        startY = 0f,
                        endY = itemHeightPx,
                    )
                )
        )
    }
}

private fun LazyListState.centeredItemIndex(itemHeightPx: Float): Int {
    val index = firstVisibleItemIndex
    return if (firstVisibleItemScrollOffset > itemHeightPx / 2) index + 1 else index
}

@Composable
private fun OrgTimePickerDialogPreviewContent(
    title: String,
    initialTime: LocalTime,
    minTime: LocalTime? = null,
    maxTime: LocalTime? = null,
    is24Hour: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.padding(16.dp),
    ) {
        OrgTimePickerDialogContent(
            modifier = Modifier.padding(24.dp),
            title = title,
            initialTime = initialTime,
            minTime = minTime,
            maxTime = maxTime,
            is24Hour = is24Hour,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTimePickerDialog12hBoundedPreview() {
    OrganisationTheme {
        OrgTimePickerDialogPreviewContent(
            title = "Select end time",
            initialTime = LocalTime.of(13, 30),
            minTime = LocalTime.of(13, 30),
            is24Hour = false,
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTimePickerDialog24hBoundedPreview() {
    OrganisationTheme {
        OrgTimePickerDialogPreviewContent(
            title = "Select start time",
            initialTime = LocalTime.of(16, 59),
            maxTime = LocalTime.of(16, 59),
            is24Hour = true,
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTimePickerDialogUnboundedPreview() {
    OrganisationTheme {
        OrgTimePickerDialogPreviewContent(
            title = "Select time",
            initialTime = LocalTime.of(9, 30),
            is24Hour = false,
        )
    }
}
