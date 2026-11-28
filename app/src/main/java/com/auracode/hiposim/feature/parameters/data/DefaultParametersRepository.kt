package com.auracode.hiposim.feature.parameters.data

import com.auracode.hiposim.core.network.ApiResult
import com.auracode.hiposim.core.network.safeApiCall
import com.auracode.hiposim.feature.parameters.domain.BonusRange
import com.auracode.hiposim.feature.parameters.domain.FinancialParameters
import com.auracode.hiposim.feature.parameters.domain.ParametersRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the parameters in force for the whole app. It starts with the reference values, so the simulator works
 * even when the API is asleep or older than `GET /api/parameters`, and replaces them when the API answers.
 */
@Singleton
class DefaultParametersRepository
    @Inject
    constructor(
        private val service: ParametersService,
    ) : ParametersRepository {
        private val _current = MutableStateFlow(FinancialParameters.Reference)
        override val current: StateFlow<FinancialParameters> = _current.asStateFlow()

        override suspend fun refresh() {
            val result = safeApiCall { service.getParameters() }
            if (result is ApiResult.Success) {
                result.data.toDomain()?.let { _current.value = it }
            }
        }
    }

/** Null when the answer makes no sense, so a bad value never replaces a good one. */
internal fun ParametersDto.toDomain(): FinancialParameters? {
    if (annualEffectiveRate <= 0.0 || annualEffectiveRate >= 1.0) return null
    if (goodPayerBonusRanges.any { it.minPrice < 0 || it.maxPrice < it.minPrice || it.bonus < 0 }) return null
    return FinancialParameters(
        annualEffectiveRate = BigDecimal.valueOf(annualEffectiveRate),
        bonusRanges =
            goodPayerBonusRanges.map {
                BonusRange(
                    BigDecimal.valueOf(it.minPrice),
                    BigDecimal.valueOf(it.maxPrice),
                    BigDecimal.valueOf(it.bonus),
                )
            },
    )
}
