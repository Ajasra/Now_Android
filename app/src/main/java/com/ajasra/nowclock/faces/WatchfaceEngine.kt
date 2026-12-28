package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.WatchfaceId

/**
 * Single dispatch point for rendering any of the 6 NOW watchfaces or the shared digital screen.
 */
object WatchfaceEngine {
    fun render(
        eink: EInkBuffer,
        face: WatchfaceId,
        state: ClockState,
        config: NowConfig,
        showDigital: Boolean,
        balanceBases: List<ByteArray> = emptyList()
    ) {
        if (showDigital) {
            DigitalFace.render(eink, state, config)
            return
        }
        when (face) {
            WatchfaceId.FEELING_ALIVE -> FeelingAliveFace.render(eink, state, config)
            WatchfaceId.BALANCE -> BalanceFace.render(eink, state, config, balanceBases)
            WatchfaceId.SAGACITY -> SagacityFace.render(eink, state, config)
            WatchfaceId.AION -> AionFace.render(eink, state, config)
            WatchfaceId.SPACETIMEMATTERING -> SpacetimematteringFace.render(eink, state, config)
            WatchfaceId.REENTRY -> ReEntryFace.render(eink, state, config)
        }
    }
}
