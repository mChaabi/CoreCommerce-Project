package OpenStore.OpenStore.controller.web;

import OpenStore.OpenStore.service.CategoryService;
import OpenStore.OpenStore.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class SeoController {

    private final ProductService products;
    private final CategoryService categories;

    @Value("${shop.base-url}") private String baseUrl;

    @GetMapping(value = "/sitemap.xml", produces = "application/xml")
    public String sitemap() {
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
        for (String path : List.of("/", "/shop", "/help")) add(xml, path);
        categories.findAll().forEach(c -> add(xml, "/shop?category=" + c.slug()));
        products.searchActiveByName("").forEach(p -> add(xml, "/products/" + p.id()));
        return xml.append("</urlset>").toString();
    }

    @GetMapping(value = "/robots.txt", produces = "text/plain")
    public String robots() {
        return "User-agent: *\nDisallow: /admin\nDisallow: /api\nDisallow: /cart\nDisallow: /checkout\n"
                + "Disallow: /orders\nDisallow: /wishlist\nDisallow: /login\nSitemap: " + baseUrl + "/sitemap.xml\n";
    }

    private void add(StringBuilder xml, String path) {
        xml.append("<url><loc>").append(baseUrl).append(path).append("</loc></url>");
    }
}
