package com.helmy.ecommerce.catalog;

import java.net.URI;

public record ImageResponse(Long id, String url) {
    public static ImageResponse from(Image image) {
        return new ImageResponse(image.getId(), publicUrl(image.getUrl()));
    }

    static String publicUrl(String url) {
        if (url == null) {
            return null;
        }
        try {
            URI uri = URI.create(url);
            if (uri.getHost() == null || uri.getUserInfo() != null) {
                return null;
            }
            if ("https".equalsIgnoreCase(uri.getScheme())) {
                return url;
            }
            if ("http".equalsIgnoreCase(uri.getScheme()) && "res.cloudinary.com".equalsIgnoreCase(uri.getHost())) {
                return "https" + url.substring(url.indexOf(':'));
            }
        } catch (IllegalArgumentException exception) {
            return null;
        }
        return null;
    }
}
