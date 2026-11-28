package com.auracode.hiposim.feature.parameters

import com.auracode.hiposim.core.network.TokenStore
import com.auracode.hiposim.feature.parameters.data.BonusRangeDto
import com.auracode.hiposim.feature.parameters.data.DefaultParametersRepository
import com.auracode.hiposim.feature.parameters.data.ParametersDto
import com.auracode.hiposim.feature.parameters.data.ParametersService
import com.auracode.hiposim.feature.parameters.domain.FinancialParameters
import com.auracode.hiposim.feature.simulation.data.DefaultSimulationRepository
import com.auracode.hiposim.feature.simulation.domain.SimulateLoanUseCase
import com.auracode.hiposim.feature.simulation.domain.ValidateSimulationFormUseCase
import com.auracode.hiposim.feature.simulation.ui.BonusHint
import com.auracode.hiposim.feature.simulation.ui.SimulationFormViewModel
import com.auracode.hiposim.testing.MainDispatcherRule
import com.auracode.hiposim.testing.StubSimulationService
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.math.BigDecimal

/** The app reads the rate and the bonus ranges that the platform administrator sets (US09 and US10). */
class ParametersTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class StubParametersService(
        var answer: suspend () -> ParametersDto,
    ) : ParametersService {
        override suspend fun getParameters(): ParametersDto = answer()
    }

    private val adminValues =
        ParametersDto(
            annualEffectiveRate = 0.0925,
            goodPayerBonusRanges =
                listOf(
                    BonusRangeDto(0.0, 250000.0, 30000.0),
                    BonusRangeDto(250000.0, 350000.0, 20000.0),
                ),
        )

    @Test
    fun theBonus_followsTheApiRules_limitsIncludedAndTheLowerRangeOnAShare() {
        val values = FinancialParameters.Reference

        assertEquals(BigDecimal("26400"), values.bonusFor(BigDecimal("200000")))
        assertEquals(BigDecimal("18200"), values.bonusFor(BigDecimal("200000.01")))
        assertEquals(BigDecimal("10000"), values.bonusFor(BigDecimal("400000")))
        assertNull(values.bonusFor(BigDecimal("400000.01")))
    }

    @Test
    fun theRepository_startsWithTheReferenceValues_andTakesThoseOfTheApi() =
        runTest {
            val repository = DefaultParametersRepository(StubParametersService { adminValues })
            assertEquals(FinancialParameters.Reference, repository.current.value)

            repository.refresh()

            assertEquals(BigDecimal("0.0925"), repository.current.value.annualEffectiveRate)
            assertEquals(BigDecimal("30000.0"), repository.current.value.bonusFor(BigDecimal("250000")))
        }

    @Test
    fun aFailure_keepsTheLastKnownValues() =
        runTest {
            val service = StubParametersService { adminValues }
            val repository = DefaultParametersRepository(service)
            repository.refresh()

            service.answer = { throw IOException("offline") }
            repository.refresh()

            assertEquals(BigDecimal("0.0925"), repository.current.value.annualEffectiveRate)
        }

    @Test
    fun anAnswerThatMakesNoSense_isIgnored() =
        runTest {
            val badRate =
                DefaultParametersRepository(StubParametersService { adminValues.copy(annualEffectiveRate = 0.0) })
            val badRange =
                DefaultParametersRepository(
                    StubParametersService {
                        adminValues.copy(goodPayerBonusRanges = listOf(BonusRangeDto(300000.0, 100000.0, 5000.0)))
                    },
                )

            badRate.refresh()
            badRange.refresh()

            assertEquals(FinancialParameters.Reference, badRate.current.value)
            assertEquals(FinancialParameters.Reference, badRange.current.value)
        }

    @Test
    fun theForm_showsAndSendsTheRateOfTheAdministrator_andHintsTheBonus() =
        runTest {
            val simulationService = StubSimulationService()
            val viewModel =
                SimulationFormViewModel(
                    validateForm = ValidateSimulationFormUseCase(),
                    simulateLoan = SimulateLoanUseCase(DefaultSimulationRepository(simulationService, TokenStore())),
                    parameters = DefaultParametersRepository(StubParametersService { adminValues }),
                )

            assertEquals("9.25%", viewModel.uiState.value.annualRate)
            // S/ 280,000 is in the second range set by the administrator.
            assertEquals(BonusHint.Eligible("S/ 20,000"), viewModel.uiState.value.bonusHint)

            viewModel.onPropertyPriceChange("500000")
            assertEquals(BonusHint.NotEligible, viewModel.uiState.value.bonusHint)

            viewModel.onPropertyPriceChange("280000")
            viewModel.onSubmit()

            assertEquals(0.0925, simulationService.requests.single().annualEffectiveRate, 0.0)
        }

    @Test
    fun withoutAnAnswer_theFormUsesTheReferenceRate() =
        runTest {
            val simulationService = StubSimulationService()
            val viewModel =
                SimulationFormViewModel(
                    validateForm = ValidateSimulationFormUseCase(),
                    simulateLoan = SimulateLoanUseCase(DefaultSimulationRepository(simulationService, TokenStore())),
                    parameters = DefaultParametersRepository(StubParametersService { throw IOException("offline") }),
                )

            viewModel.onSubmit()

            assertEquals("8.85%", viewModel.uiState.value.annualRate)
            assertEquals(0.0885, simulationService.requests.single().annualEffectiveRate, 0.0)
        }
}
