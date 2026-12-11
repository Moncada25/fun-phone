package com.bookverse.contacts.ui.screens.qr

import com.bookverse.contacts.utils.ImageDimensions
import com.bookverse.contacts.utils.ImageSizingPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class QrGalleryImageTargetTest {
    @Test
    fun largePhotosAreDownsampledToTheLongEdgeLimit() {
        assertEquals(
            ImageDimensions(width = 2000, height = 1500),
            ImageSizingPolicy.fit(sourceWidth = 8000, sourceHeight = 6000, target = QrGalleryImageTarget),
        )
    }

    @Test
    fun smallImagesKeepTheirSize() {
        assertEquals(
            ImageDimensions(width = 640, height = 480),
            ImageSizingPolicy.fit(sourceWidth = 640, sourceHeight = 480, target = QrGalleryImageTarget),
        )
    }
}
