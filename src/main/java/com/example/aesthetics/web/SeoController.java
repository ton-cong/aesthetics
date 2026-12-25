package com.example.aesthetics.web;

import com.example.aesthetics.product.ProductRepository;
import java.util.stream.Collectors;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
public class SeoController {
    private final ProductRepository productRepository;

    public SeoController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        String products = productRepository.findAll().stream()
                .map(product -> "<url><loc>" + escapeXml(baseUrl + "/products/" + product.getId()) + "</loc></url>")
                .collect(Collectors.joining());
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">"
                + "<url><loc>" + escapeXml(baseUrl + "/") + "</loc></url>"
                + products + "</urlset>";
    }

    private String escapeXml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
