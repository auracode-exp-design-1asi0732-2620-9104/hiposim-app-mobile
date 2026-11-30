package com.auracode.hiposim.feature.parameters.domain

import com.auracode.hiposim.feature.simulation.domain.SimulationConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal

/** One price range of the Good Payer Bonus. Both limits are included. */
data class BonusRange(
    val minPrice: BigDecimal,
    val maxPrice: BigDecimal,
    val bonus: BigDecimal,
)

/**
 * Financial parameters in force, set by the platform administrator (US09 and US10) and read from
 * `GET /api/parameters`.
 */
data class FinancialParameters(
    /** Reference TEA as a fraction: `0.0885` means 8.85%. */
    val annualEffectiveRate: BigDecimal,
    val bonusRanges: List<BonusRange>,
) {
    /**
     * Bonus the API would apply to [propertyPrice], or null when the price is outside every range. A price shared by
     * two ranges takes the lower one, the same rule the API follows.
     */
    fun bonusFor(propertyPrice: BigDecimal): BigDecimal? =
        bonusRanges
            .sortedBy { it.minPrice }
            .firstOrNull { propertyPrice >= it.minPrice && propertyPrice <= it.maxPrice }
            ?.bonus

    companion object {
        /**
         * Values used until the API answers, or when it cannot be reached: the reference rate agreed by the team and
         * the ranges the API starts with.
         */
        val Reference =
            FinancialParameters(
                annualEffectiveRate = SimulationConfig.ANNUAL_EFFECTIVE_RATE,
                bonusRanges =
                    listOf(
                        BonusRange(BigDecimal.ZERO, BigDecimal("200000"), BigDecimal("26400")),
                        BonusRange(BigDecimal("200000"), BigDecimal("300000"), BigDecimal("18200")),
                        BonusRange(BigDecimal("300000"), BigDecimal("400000"), BigDecimal("10000")),
                    ),
            )
    }
}

/** The parameters in force. It always has a value: the reference one until the API answers. */
interface ParametersRepository {
    val current: StateFlow<FinancialParameters>

    /** Asks the API for the values in force. A failure keeps the last known values. */
    suspend fun refresh()
}

/** Always the reference values. The default where a class is built by hand, as in the unit tests. */
object ReferenceParametersRepository : ParametersRepository {
    override val current: StateFlow<FinancialParameters> =
        MutableStateFlow(FinancialParameters.Reference).asStateFlow()

    override suspend fun refresh() = Unit
}
