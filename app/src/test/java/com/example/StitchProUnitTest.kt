package com.example

import com.example.data.local.entity.ClothingOrderEntity
import com.example.domain.model.ClothingCategory
import com.example.domain.model.CustomMeasurementField
import com.example.domain.model.MeasurementUnit
import com.example.domain.model.OrderStatus
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StitchProUnitTest {

    @Test
    fun `currency formatting uses commas and naira symbol by default`() {
        assertEquals("₦50,000", Formatters.formatCurrency(50000.0))
        assertEquals("₦20,000", Formatters.formatCurrency(20000.0))
        assertEquals("₦1,250,500.50", Formatters.formatCurrency(1250500.50))
        assertEquals("$1,200", Formatters.formatCurrency(1200.0, "$"))
    }

    @Test
    fun `measurement unit conversion between inches and centimetres is accurate`() {
        val inToCm = Formatters.convertMeasurement(10.0, MeasurementUnit.INCHES, MeasurementUnit.CENTIMETERS)
        assertEquals(25.4, inToCm!!, 0.01)

        val cmToIn = Formatters.convertMeasurement(25.4, MeasurementUnit.CENTIMETERS, MeasurementUnit.INCHES)
        assertEquals(10.0, cmToIn!!, 0.01)
    }

    @Test
    fun `order outstanding balance calculates accurately and clamps at zero`() {
        val order = ClothingOrderEntity(
            orderNumber = "SP-2026-001",
            customerId = 1L,
            clothingCategory = ClothingCategory.AGBADA.displayName,
            designDescription = "Gold embroidered Agbada",
            fabricType = "Cashmere",
            fabricColor = "Ivory",
            sewingCharge = 50000.0,
            depositPaid = 20000.0,
            expectedDeliveryDate = System.currentTimeMillis()
        )
        assertEquals(30000.0, order.outstandingBalance, 0.001)

        val overpaidOrder = order.copy(depositPaid = 55000.0)
        assertEquals(0.0, overpaidOrder.outstandingBalance, 0.001)
    }

    @Test
    fun `all 10 order stages and 14 clothing categories are configured`() {
        assertEquals(10, OrderStatus.entries.size)
        assertEquals(9, OrderStatus.workflowSteps.size)
        assertEquals(14, ClothingCategory.entries.size)
    }

    @Test
    fun `custom measurement fields and photo path lists serialize cleanly`() {
        val fields = listOf(CustomMeasurementField("Agbada Width", "44"))
        val json = Formatters.toCustomFieldsJson(fields)
        val parsed = Formatters.parseCustomFields(json)
        assertEquals(1, parsed.size)
        assertEquals("Agbada Width", parsed[0].name)
        assertEquals("44", parsed[0].value)

        val photos = listOf("/files/images/a.jpg", "/files/images/b.jpg")
        val pJson = Formatters.toJsonStringList(photos)
        val pParsed = Formatters.parseStringList(pJson)
        assertTrue(pParsed == photos)
    }
}
