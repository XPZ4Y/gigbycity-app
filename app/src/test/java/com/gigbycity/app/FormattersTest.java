/*
Purpose: Verify price, date, padding, and countdown formatting helpers.
Classes: FormattersTest.
*/
package com.gigbycity.app;

import com.gigbycity.app.util.Formatters;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FormattersTest {
    @Test
    public void testFormatPrice() {
        assertEquals("FREE", Formatters.formatPrice(0));
        assertEquals("\u20B9500", Formatters.formatPrice(500));
        assertEquals("\u20B9999.50", Formatters.formatPrice(999.5));
    }

    @Test
    public void testFormatShortDate() {
        assertEquals("Dec 26", Formatters.formatShortDate("2026-12-26"));
        assertEquals("TBA", Formatters.formatShortDate(""));
    }

    @Test
    public void testPad2() {
        assertEquals("00", Formatters.pad2(0));
        assertEquals("09", Formatters.pad2(9));
        assertEquals("14", Formatters.pad2(14));
    }
}
