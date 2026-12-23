package com.helmy.ecommerce.catalog;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ImageResponseTest {
    @Test
    void safelyMapsLegacyDeliveryUrls() {
        assertThat(ImageResponse.publicUrl("http://res.cloudinary.com/store/image/upload/product.png"))
                .isEqualTo("https://res.cloudinary.com/store/image/upload/product.png");
        assertThat(ImageResponse.publicUrl("http://untrusted.example/image.png")).isNull();
        assertThat(ImageResponse.publicUrl("javascript:alert(1)")).isNull();
        assertThat(ImageResponse.publicUrl("https://user@example.test/image.png")).isNull();
        assertThat(ImageResponse.publicUrl("https://example.test/image.png"))
                .isEqualTo("https://example.test/image.png");
    }
}
