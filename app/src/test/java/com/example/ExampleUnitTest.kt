package com.example

import com.example.ui.screens.calculateLoanEstimate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun zeroInterestLoanEstimateDividesEvenly() {
    val estimate = calculateLoanEstimate(
      principalUgx = 2_000_000L,
      months = 10,
      monthlyRatePercent = 0.0,
    )
    assertEquals(200_000L, estimate.monthlyRepaymentUgx)
    assertEquals(2_000_000L, estimate.totalRepaymentUgx)
    assertEquals(0L, estimate.totalInterestUgx)
  }

  @Test
  fun interestBearingLoanEstimateIncludesInterest() {
    val estimate = calculateLoanEstimate(
      principalUgx = 2_000_000L,
      months = 12,
      monthlyRatePercent = 2.0,
    )
    assertTrue(estimate.monthlyRepaymentUgx > 180_000L)
    assertTrue(estimate.totalRepaymentUgx > 2_000_000L)
    assertEquals(estimate.totalRepaymentUgx - estimate.principalUgx, estimate.totalInterestUgx)
  }
}
