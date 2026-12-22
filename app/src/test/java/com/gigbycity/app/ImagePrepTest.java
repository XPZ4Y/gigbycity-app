/*
Purpose: Verify sample-size calculation math in ImagePrep.
Classes: ImagePrepTest.
*/
package com.gigbycity.app;

import com.gigbycity.app.util.ImagePrep;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ImagePrepTest {
    @Test
    public void testCalculateSampleSize() {
        assertEquals(1, ImagePrep.calculateSampleSize(1200, 800, 1600));
        assertEquals(1, ImagePrep.calculateSampleSize(1600, 1600, 1600));
        assertEquals(2, ImagePrep.calculateSampleSize(3200, 1800, 1600));
        assertEquals(4, ImagePrep.calculateSampleSize(4000, 3000, 1600));
        assertEquals(1, ImagePrep.calculateSampleSize(0, 0, 1600));
    }
}
