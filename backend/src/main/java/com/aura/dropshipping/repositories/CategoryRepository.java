package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.Category;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends MongoRepository<Category, String> {
    
    Optional<Category> findByName(String name);
    
    Optional<Category> findBySlug(String slug);
    
    List<Category> findByParentId(String parentId);
    
    List<Category> findByActiveTrue();
    
    List<Category> findByFeaturedTrueAndActiveTrue();
    
    @Query("{ 'level': 0 }")
    List<Category> findRootCategories();
    
    boolean existsByName(String name);
}