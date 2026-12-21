package com.example.cropitalize.core

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

data class ProfitAllocationBreakdown(
    val harvestRevenue: Double,
    val projectExpenses: Double,
    val contractualAdjustments: Double,
    val netDistributableProfit: Double,
    val investorPool70: Double,
    val corporationShare25: Double,
    val farmerIncentive5: Double
)

/**
 * Trusted financial calculation rules mirroring backend Firestore rules.
 * Allocations are derived ONLY from realized, verified net distributable profits:
 *  - 70% Investors
 *  - 25% Corporation
 *  - 5% Farmer Incentives & Benefits
 */
object FinancialCalculator {
    const val INVESTOR_SHARE_RATIO = 0.70
    const val CORPORATION_SHARE_RATIO = 0.25
    const val FARMER_INCENTIVE_RATIO = 0.05

    fun roundCents(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun calculateProfitDistribution(
        harvestRevenue: Double,
        projectExpenses: Double,
        contractualAdjustments: Double
    ): ProfitAllocationBreakdown {
        val safeRevenue = max(0.0, harvestRevenue)
        val safeExpenses = max(0.0, projectExpenses)
        val safeAdjustments = max(0.0, contractualAdjustments)
        val netProfit = roundCents(max(0.0, safeRevenue - safeExpenses - safeAdjustments))
        val investorPool = roundCents(netProfit * INVESTOR_SHARE_RATIO)
        val corporationShare = roundCents(netProfit * CORPORATION_SHARE_RATIO)
        // Assign exact remainder to farmer 5% bucket so sum == netDistributableProfit to the cent
        val farmerIncentive = roundCents(max(0.0, netProfit - investorPool - corporationShare))

        return ProfitAllocationBreakdown(
            harvestRevenue = roundCents(safeRevenue),
            projectExpenses = roundCents(safeExpenses),
            contractualAdjustments = roundCents(safeAdjustments),
            netDistributableProfit = netProfit,
            investorPool70 = investorPool,
            corporationShare25 = corporationShare,
            farmerIncentive5 = farmerIncentive
        )
    }

    fun calculateInvestorShareOfPool(
        investorContribution: Double,
        totalVerifiedProjectFunding: Double,
        investorPool70: Double
    ): Double {
        if (investorContribution <= 0.0 || totalVerifiedProjectFunding <= 0.0 || investorPool70 <= 0.0) {
            return 0.0
        }
        val ratio = (investorContribution / totalVerifiedProjectFunding).coerceIn(0.0, 1.0)
        return roundCents(investorPool70 * ratio)
    }

    fun calculateDiscountedProductPrice(
        basePrice: Double,
        discountPercent: Double,
        isInvestorEligible: Boolean
    ): Double {
        val safePrice = max(0.0, basePrice)
        if (!isInvestorEligible) return roundCents(safePrice)
        val clampedDiscount = discountPercent.coerceIn(0.0, 70.0)
        return roundCents(safePrice * (1.0 - clampedDiscount / 100.0))
    }

    fun formatCurrency(amount: Double): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale.US)
        return fmt.format(amount)
    }
}
