/*
Purpose: Verify QR payload formatting, splitting, and ObjectId validation.
Classes: QrHelperTest.
*/
package com.gigbycity.app;

import com.gigbycity.app.util.QrHelper;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class QrHelperTest {
    private static final String EVENT_ID = "69bce1d58b4655ccaaa18cc8";
    private static final String TICKET_ID = "71adf2048b4655ccaaa18e91";

    @Test
    public void testFormatAndParsePayload() {
        String payload = QrHelper.formatPayload(EVENT_ID, TICKET_ID);
        assertEquals(EVENT_ID + "-" + TICKET_ID, payload);
        String[] parts = QrHelper.parsePayload(payload);
        assertNotNull(parts);
        assertEquals(EVENT_ID, parts[0]);
        assertEquals(TICKET_ID, parts[1]);
    }

    @Test
    public void testInvalidPayloadReturnsNull() {
        assertNull(QrHelper.parsePayload("invalid"));
        assertNull(QrHelper.parsePayload("123-456"));
        assertNull(QrHelper.parsePayload(""));
        assertNull(QrHelper.parsePayload(null));
    }

    @Test
    public void testObjectIdValidation() {
        assertTrue(QrHelper.isObjectId(EVENT_ID));
        assertFalse(QrHelper.isObjectId("short"));
        assertFalse(QrHelper.isObjectId("zzzzzzzzzzzzzzzzzzzzzzzz"));
    }
}
