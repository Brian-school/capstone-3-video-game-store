package org.yearup.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.yearup.models.Category;
import org.yearup.repository.CategoryRepository;

import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class CategoryService
{
    private final CategoryRepository categoryRepository;

    public List<Category> getAllCategories()
    {
        return categoryRepository.findAll();
    }

    public Optional<Category> getById(int categoryId)
    {
        return categoryRepository.findById(categoryId);
    }

    public Category create(Category category)
    {
        return categoryRepository.save(category);
    }

    public Optional<Category> update(int categoryId, Category category)
    {
        return categoryRepository.findById(categoryId).map(existing -> {
            existing.setDescription(category.getDescription());
            existing.setName(category.getName());
            return categoryRepository.save(existing);
        });

    }

    public void delete(int categoryId)
    {
        categoryRepository.deleteById(categoryId);
    }
}
