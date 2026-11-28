package com.auracode.hiposim.feature.parameters.data

import com.auracode.hiposim.feature.parameters.domain.FinancialParameters
import kotlinx.serialization.Serializable
import retrofit2.http.GET

@Serializable
data class BonusRangeDto(
    val minPrice: Double,
    val maxPrice: Double,
    val bonus: Double,
)

/** Body of `GET /api/parameters`. `effectiveFrom` is not used by the app and is ignored. */
@Serializable
data class ParametersDto(
    val annualEffectiveRate: Double,
    val goodPayerBonusRanges: List<BonusRangeDto>,
)

/** Public endpoint: it needs no session. */
interface ParametersService {
    @GET("api/parameters")
    suspend fun getParameters(): ParametersDto
}

/** In-memory stand-in used with `USE_FAKE_API`: it answers the reference values. */
class FakeParametersService(
    private val parameters: FinancialParameters = FinancialParameters.Reference,
) : ParametersService {
    override suspend fun getParameters(): ParametersDto =
        ParametersDto(
            annualEffectiveRate = parameters.annualEffectiveRate.toDouble(),
            goodPayerBonusRanges =
                parameters.bonusRanges.map {
                    BonusRangeDto(it.minPrice.toDouble(), it.maxPrice.toDouble(), it.bonus.toDouble())
                },
        )
}
