package com.bazrkar.perpwalletapp.simulator

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

enum class TradeSide {
    LONG,
    SHORT
}

enum class OrderType {
    MARKET,
    LIMIT
}

data class Position(
    val side: TradeSide,
    val entryPrice: BigDecimal,
    val quantity: BigDecimal,
    val leverage: Int,
    val stopLoss: BigDecimal? = null,
    val takeProfit: BigDecimal? = null
) {
    fun pnl(currentPrice: BigDecimal): BigDecimal {

        val priceMove = when (side) {
            TradeSide.LONG ->
                currentPrice.subtract(entryPrice)

            TradeSide.SHORT ->
                entryPrice.subtract(currentPrice)
        }

        return priceMove
            .multiply(quantity)
            .setScale(8, RoundingMode.DOWN)
    }

    fun notional(): BigDecimal =
        entryPrice.multiply(quantity)
}

data class TradeRecord(
    val side: TradeSide,
    val orderType: OrderType,
    val entryPrice: BigDecimal,
    val exitPrice: BigDecimal?,
    val quantity: BigDecimal,
    val leverage: Int,
    val pnl: BigDecimal,
    val reason: String
)

data class SimulatorState(
    val walletBalance: BigDecimal = BigDecimal("10000"),
    val currentPrice: BigDecimal = BigDecimal("100000"),
    val position: Position? = null,
    val pendingLimit: Position? = null,
    val history: List<TradeRecord> = emptyList()
) {
    val unrealizedPnl: BigDecimal
        get() = position?.pnl(currentPrice) ?: BigDecimal.ZERO

    val equity: BigDecimal
        get() = walletBalance.add(unrealizedPnl)

    val usedMargin: BigDecimal
        get() {
            val p = position ?: return BigDecimal.ZERO
            if (p.leverage <= 0) return BigDecimal.ZERO
            return p.notional()
                .divide(BigDecimal(p.leverage), 8, RoundingMode.DOWN)
        }
}

object SimulatorEngine {

    fun openMarket(
        state: SimulatorState,
        side: TradeSide,
        margin: BigDecimal,
        leverage: Int,
        stopLoss: BigDecimal? = null,
        takeProfit: BigDecimal? = null
    ): SimulatorState {

        if (state.position != null) return state
        if (margin <= BigDecimal.ZERO) return state
        if (leverage !in 1..50) return state
        if (margin > state.walletBalance) return state
        if (state.currentPrice <= BigDecimal.ZERO) return state

        val notional = margin.multiply(BigDecimal(leverage))

        val quantity = notional.divide(
            state.currentPrice,
            8,
            RoundingMode.DOWN
        )

        if (quantity <= BigDecimal.ZERO) return state

        return state.copy(
            walletBalance = state.walletBalance.subtract(margin),
            position = Position(
                side = side,
                entryPrice = state.currentPrice,
                quantity = quantity,
                leverage = leverage,
                stopLoss = stopLoss,
                takeProfit = takeProfit
            )
        )
    }

    fun closePosition(
        state: SimulatorState,
        reason: String = "Manual close"
    ): SimulatorState {

        val p = state.position ?: return state

        val pnl = p.pnl(state.currentPrice)

        val returnedMargin = p
            .notional()
            .divide(
                BigDecimal(p.leverage),
                8,
                RoundingMode.DOWN
            )

        val balance = state.walletBalance
            .add(returnedMargin)
            .add(pnl)

        val record = TradeRecord(
            side = p.side,
            orderType = OrderType.MARKET,
            entryPrice = p.entryPrice,
            exitPrice = state.currentPrice,
            quantity = p.quantity,
            leverage = p.leverage,
            pnl = pnl,
            reason = reason
        )

        return state.copy(
            walletBalance = balance,
            position = null,
            history = state.history + record
        )
    }

    fun updatePrice(
        state: SimulatorState,
        newPrice: BigDecimal
    ): SimulatorState {

        if (newPrice <= BigDecimal.ZERO) return state

        var next = state.copy(currentPrice = newPrice)

        val p = next.position ?: return next

        val shouldStop =
            p.stopLoss != null &&
                when (p.side) {
                    TradeSide.LONG -> newPrice <= p.stopLoss
                    TradeSide.SHORT -> newPrice >= p.stopLoss
                }

        val shouldTakeProfit =
            p.takeProfit != null &&
                when (p.side) {
                    TradeSide.LONG -> newPrice >= p.takeProfit
                    TradeSide.SHORT -> newPrice <= p.takeProfit
                }

        if (shouldStop) {
            next = closePosition(next, "Stop Loss")
        } else if (shouldTakeProfit) {
            next = closePosition(next, "Take Profit")
        } else if (isLiquidated(next)) {
            next = closePosition(next, "Liquidation")
        }

        return next
    }

    fun isLiquidated(state: SimulatorState): Boolean {

        val p = state.position ?: return false

        val margin = p
            .notional()
            .divide(
                BigDecimal(p.leverage),
                8,
                RoundingMode.DOWN
            )

        if (margin <= BigDecimal.ZERO) return false

        val pnl = p.pnl(state.currentPrice)

        return pnl <= margin.negate()
            .multiply(BigDecimal("0.90"))
    }

    fun totalRealizedPnl(state: SimulatorState): BigDecimal =
        state.history.fold(BigDecimal.ZERO) { total, item ->
            total.add(item.pnl)
        }

    fun winRate(state: SimulatorState): Double {

        if (state.history.isEmpty()) return 0.0

        val wins = state.history.count {
            it.pnl > BigDecimal.ZERO
        }

        return wins.toDouble() / state.history.size.toDouble()
    }

    fun maxDrawdown(state: SimulatorState): BigDecimal {

        if (state.history.isEmpty()) {
            return BigDecimal.ZERO
        }

        var peak = BigDecimal("10000")
        var equity = BigDecimal("10000")
        var maxDd = BigDecimal.ZERO

        for (trade in state.history) {
            equity = equity.add(trade.pnl)

            if (equity > peak) {
                peak = equity
            }

            val drawdown = peak.subtract(equity)

            if (drawdown > maxDd) {
                maxDd = drawdown
            }
        }

        return maxDd
    }
}
