package com.bazrkar.perpwalletapp.tools

import java.math.BigDecimal
import java.math.RoundingMode

data class RiskResult(
    val riskAmount: BigDecimal,
    val stopDistance: BigDecimal,
    val positionSize: BigDecimal
)

object RiskCalculator {

    fun calculate(
        accountBalance: BigDecimal,
        riskPercent: BigDecimal,
        entryPrice: BigDecimal,
        stopPrice: BigDecimal
    ): RiskResult {

        if (
            accountBalance <= BigDecimal.ZERO ||
            riskPercent <= BigDecimal.ZERO ||
            entryPrice <= BigDecimal.ZERO
        ) {
            return RiskResult(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO
            )
        }

        val riskAmount = accountBalance
            .multiply(riskPercent)
            .divide(BigDecimal("100"), 8, RoundingMode.DOWN)

        val stopDistance = (entryPrice - stopPrice).abs()

        val positionSize =
            if (stopDistance > BigDecimal.ZERO) {
                riskAmount.divide(
                    stopDistance,
                    8,
                    RoundingMode.DOWN
                )
            } else {
                BigDecimal.ZERO
            }

        return RiskResult(
            riskAmount = riskAmount,
            stopDistance = stopDistance,
            positionSize = positionSize
        )
    }
}
