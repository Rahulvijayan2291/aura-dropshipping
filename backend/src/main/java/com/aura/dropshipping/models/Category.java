package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "categories")
public class Category {
    
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String name;
    
    @Indexed(unique = true)
    private String slug;
    
    private String description;
    private String image;
    private String icon;
    
    private String parentId;
    private String parentName;
    
    @Builder.Default
    private List<String> subcategories = new ArrayList<>();
    
    private int level;
    private String path;
    
    private boolean active;
    private boolean featured;
    
    private int productCount;
    private int sortOrder;
    
    private String metaTitle;
    private String metaDescription;
    private String metaKeywords;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
}