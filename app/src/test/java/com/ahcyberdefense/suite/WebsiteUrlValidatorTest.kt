package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.security.WebsiteUrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsiteUrlValidatorTest {

    @Test
    fun normalizesBareDomainToHttps() {
        val res = WebsiteUrlValidator.validate("example.com")
        assertTrue(res is WebsiteUrlValidator.ValidationResult.Valid)
        val valid = res as WebsiteUrlValidator.ValidationResult.Valid
        assertEquals("https://example.com", valid.normalizedUrl)
        assertEquals("https", valid.scheme)
    }

    @Test
    fun rejectsEmptyAndInvalidSchemes() {
        assertTrue(WebsiteUrlValidator.validate("") is WebsiteUrlValidator.ValidationResult.Invalid)
        assertTrue(WebsiteUrlValidator.validate("ftp://example.com") is WebsiteUrlValidator.ValidationResult.Invalid)
        assertTrue(WebsiteUrlValidator.validate("https://bad host.com") is WebsiteUrlValidator.ValidationResult.Invalid)
    }
}
