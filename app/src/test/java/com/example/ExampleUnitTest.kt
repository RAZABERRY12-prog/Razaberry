package com.example

import com.example.cropitalize.core.FinancialCalculator
import com.example.cropitalize.data.model.FarmMonitoringRecord
import com.example.cropitalize.data.streaming.DefaultFarmStreamGateway
import com.example.cropitalize.data.streaming.StreamConnectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `profit distribution computes 70 25 5 split accurately`() {
        val result = FinancialCalculator.calculateProfitDistribution(
            harvestRevenue = 18_000.0,
            projectExpenses = 7_200.0,
            contractualAdjustments = 800.0
        )
        assertEquals(10_000.0, result.netDistributableProfit, 0.001)
        assertEquals(7_000.0, result.investorPool70, 0.001)
        assertEquals(2_500.0, result.corporationShare25, 0.001)
        assertEquals(500.0, result.farmerIncentive5, 0.001)
    }

    @Test
    fun `profit distribution handles odd cents and zero loss cleanly`() {
        val odd = FinancialCalculator.calculateProfitDistribution(
            harvestRevenue = 100.33,
            projectExpenses = 0.0,
            contractualAdjustments = 0.0
        )
        val totalSplit = FinancialCalculator.roundCents(
            odd.investorPool70 + odd.corporationShare25 + odd.farmerIncentive5
        )
        assertEquals(odd.netDistributableProfit, totalSplit, 0.001)

        val loss = FinancialCalculator.calculateProfitDistribution(
            harvestRevenue = 1_000.0,
            projectExpenses = 1_500.0,
            contractualAdjustments = 200.0
        )
        assertEquals(0.0, loss.netDistributableProfit, 0.001)
        assertEquals(0.0, loss.investorPool70, 0.001)
        assertEquals(0.0, loss.corporationShare25, 0.001)
        assertEquals(0.0, loss.farmerIncentive5, 0.001)
    }

    @Test
    fun `investor pool share and organic produce discount clamp properly`() {
        val share = FinancialCalculator.calculateInvestorShareOfPool(
            investorContribution = 5_000.0,
            totalVerifiedProjectFunding = 20_000.0,
            investorPool70 = 7_000.0
        )
        assertEquals(1_750.0, share, 0.001)

        val discounted = FinancialCalculator.calculateDiscountedProductPrice(
            basePrice = 40.0,
            discountPercent = 15.0,
            isInvestorEligible = true
        )
        assertEquals(34.0, discounted, 0.001)

        val nonEligible = FinancialCalculator.calculateDiscountedProductPrice(
            basePrice = 40.0,
            discountPercent = 15.0,
            isInvestorEligible = false
        )
        assertEquals(40.0, nonEligible, 0.001)
    }

    @Test
    fun `stream gateway handles hls webrtc offline and unconfigured states safely`() {
        val gateway = DefaultFarmStreamGateway()

        val unconfigured = gateway.resolveStreamState(FarmMonitoringRecord(streamProtocol = "NONE", streamUrl = ""))
        assertTrue(unconfigured is StreamConnectionState.Unconfigured)

        val offline = gateway.resolveStreamState(
            FarmMonitoringRecord(streamProtocol = "HLS", streamUrl = "https://cdn.example.com/live.m3u8", cameraStatus = "offline")
        )
        assertTrue(offline is StreamConnectionState.Offline)

        val hls = gateway.resolveStreamState(
            FarmMonitoringRecord(streamProtocol = "HLS", streamUrl = "https://cdn.example.com/live.m3u8", cameraStatus = "online")
        )
        assertTrue(hls is StreamConnectionState.LiveHls)

        val webrtc = gateway.resolveStreamState(
            FarmMonitoringRecord(streamProtocol = "WEBRTC", streamUrl = "wss://rtc.example.com/stream", cameraStatus = "online")
        )
        assertTrue(webrtc is StreamConnectionState.ExternalWebRtcGateway)
    }
}
