package com.example.aesthetics.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service = service; }
    record ProductRequest(@NotBlank @Size(max = 200) String name,
                          @NotNull @DecimalMin("0.0") BigDecimal price,
                          @Size(max = 10000) String description) { }
    @GetMapping public List<Product> all(@RequestParam(required = false) String q) { return service.search(q); }
    @GetMapping("/{id}") public Product one(@PathVariable Long id) { return service.find(id); }
    @PostMapping public ResponseEntity<Product> create(@Valid @RequestBody ProductRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(service.save(new Product(r.name(), r.price(), r.description()))); }
    @PutMapping("/{id}") public Product update(@PathVariable Long id, @Valid @RequestBody ProductRequest r) { Product p = service.find(id); p.setName(r.name()); p.setPrice(r.price()); p.setDescription(r.description()); return service.save(p); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
    @PostMapping("/{id}/images") public Product upload(@PathVariable Long id, @RequestParam("files") List<MultipartFile> files) throws java.io.IOException { return service.addImages(id, files); }
    @DeleteMapping("/{id}/images/{imageId}") public Product deleteImage(@PathVariable Long id, @PathVariable String imageId) { return service.deleteImage(id, imageId); }
    @org.springframework.web.bind.annotation.ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConfigurationError(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", ex.getMessage()));
    }
}
