package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.ProductDtos;

public final class JsonLd {

    private JsonLd() {}

    public static String product(ProductDtos.ProductResponse p, String baseUrl) {
        String image = p.imageUrl() == null ? "" : p.imageUrl().startsWith("http") ? p.imageUrl() : baseUrl + p.imageUrl();
        return "{\"@context\":\"https://schema.org\",\"@type\":\"Product\""
                + ",\"name\":" + str(p.name()) + ",\"sku\":" + str(p.sku())
                + ",\"image\":" + str(image) + ",\"description\":" + str(p.description())
                + ",\"offers\":{\"@type\":\"Offer\",\"priceCurrency\":\"USD\",\"price\":\"" + p.price().toPlainString() + "\""
                + ",\"availability\":\"https://schema.org/" + (p.stockQty() > 0 ? "InStock" : "OutOfStock") + "\""
                + ",\"url\":" + str(baseUrl + "/products/" + p.id()) + "}}";
    }

    private static String str(String s) {
        if (s == null) return "\"\"";
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '<', '>', '&' -> b.append(String.format("\\u%04x", (int) c));
                default -> b.append(c < 0x20 ? String.format("\\u%04x", (int) c) : String.valueOf(c));
            }
        }
        return b.append('"').toString();
    }
}