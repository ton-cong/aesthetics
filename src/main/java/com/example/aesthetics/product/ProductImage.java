package com.example.aesthetics.product;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class ProductImage {
    @Column(name = "image_id", nullable = false, length = 36)
    private String id;
    @Column(length = 255)
    private String originalName;
    @Column(length = 100)
    private String contentType;
    @Column(length = 1024)
    private String url;
    @Column(name = "public_id", length = 512)
    private String publicId;
    public ProductImage() { }
    public ProductImage(String id, String originalName, String contentType, String url, String publicId) { this.id=id; this.originalName=originalName; this.contentType=contentType; this.url=url; this.publicId=publicId; }
    public String getId() { return id; }
    public String getOriginalName() { return originalName; }
    public String getContentType() { return contentType; }
    public String getUrl() { return url; }
    public String getPublicId() { return publicId; }
}
