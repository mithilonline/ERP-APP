package com.example

import com.example.data.remote.CreateSalesOrderItemRequest
import com.example.data.remote.CreateSalesOrderRequest
import com.example.data.remote.ErpNextClientFactory
import com.example.data.remote.ErpNextConfig
import com.example.data.remote.FrappeUserSession
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ErpNextCompanyResolutionTest {

    @After
    fun tearDown() {
        ErpNextConfig.updateActiveSession(null)
        ErpNextConfig.updateResolvedCompany(null)
    }

    @Test
    fun placeholderCompanyStringsAreRejected() {
        assertTrue(ErpNextConfig.isPlaceholderCompany(null))
        assertTrue(ErpNextConfig.isPlaceholderCompany(""))
        assertTrue(ErpNextConfig.isPlaceholderCompany("   "))
        assertTrue(ErpNextConfig.isPlaceholderCompany("Your Company"))
        assertTrue(ErpNextConfig.isPlaceholderCompany("your company"))
        assertTrue(ErpNextConfig.isPlaceholderCompany("Default Company"))
        assertFalse(ErpNextConfig.isPlaceholderCompany("Acme Enterprises Pvt Ltd"))
    }

    @Test
    fun apiCompanyIsNullWhenOnlyPlaceholderExists() {
        ErpNextConfig.updateActiveSession(null)
        ErpNextConfig.updateResolvedCompany("Your Company")
        assertNull(ErpNextConfig.apiCompany)
    }

    @Test
    fun apiCompanyPrefersSessionAndResolvedCompany() {
        val session = FrappeUserSession(
            siteUrl = "https://erp.example.com",
            userId = "sales@example.com",
            fullName = "Sales Rep",
            sessionId = "sid-123",
            loggedInAt = 1L,
            defaultCompany = "Mithil Creations"
        )
        ErpNextConfig.updateActiveSession(session)
        assertEquals("Mithil Creations", ErpNextConfig.apiCompany)

        ErpNextConfig.updateResolvedCompany("Second Unit")
        assertEquals("Second Unit", ErpNextConfig.apiCompany)
    }

    @Test
    fun salesOrderRequestOmitsNullCompanyFromJsonPayload() {
        val request = CreateSalesOrderRequest(
            customer = "CUST-0001",
            company = null,
            deliveryDate = "2026-12-20",
            items = listOf(
                CreateSalesOrderItemRequest(
                    itemCode = "ITEM-1",
                    itemName = "Item 1",
                    qty = 1,
                    rate = 100.0,
                    deliveryDate = "2026-12-20"
                )
            )
        )
        val json = ErpNextClientFactory.moshi.adapter(CreateSalesOrderRequest::class.java).toJson(request)
        assertFalse(json.contains("\"company\""))
        assertFalse(json.contains("Your Company"))
    }
}
