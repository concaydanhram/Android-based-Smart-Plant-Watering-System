package com.smartplant.watering.ui.dashboard

import com.smartplant.watering.data.model.Actuator
import kotlin.math.roundToInt

/** Display and slider settings for each actuator's auto threshold. */
data class ControlSpec(
    val actuator: Actuator,
    val title: String,
    val thresholdLabel: String,
    val autoHint: String,
    val unit: String,
    val range: ClosedFloatingPointRange<Float>,
    val step: Float,
) {
    fun normalize(value: Float): Float =
        ((value / step).roundToInt() * step).coerceIn(range.start, range.endInclusive)

    fun format(value: Float): String =
        if (step >= 1f) "${value.roundToInt()} $unit" else "${"%.1f".format(value)} $unit"
}

val ControlSpecs: List<ControlSpec> = listOf(
    ControlSpec(
        actuator = Actuator.PUMP,
        title = "Bơm nước",
        thresholdLabel = "Ngưỡng độ ẩm đất",
        autoHint = "Bật khi độ ẩm đất thấp hơn ngưỡng",
        unit = "%",
        range = 0f..100f,
        step = 1f,
    ),
    ControlSpec(
        actuator = Actuator.FAN,
        title = "Quạt",
        thresholdLabel = "Ngưỡng độ ẩm không khí",
        autoHint = "Bật khi độ ẩm không khí đạt ngưỡng, tắt khi giảm 5% dưới ngưỡng",
        unit = "%",
        range = 30f..100f,
        step = 1f,
    ),
    ControlSpec(
        actuator = Actuator.LIGHT,
        title = "Đèn",
        thresholdLabel = "Ngưỡng cường độ ánh sáng",
        autoHint = "Bật khi ánh sáng thấp hơn ngưỡng, tắt khi cao hơn ngưỡng 50 lux",
        unit = "lux",
        range = 0f..2000f,
        step = 10f,
    ),
)
