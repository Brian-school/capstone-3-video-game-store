package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.Category;
import org.yearup.repository.CategoryRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @InjectMocks
    CategoryService categoryService;

    @Mock
    CategoryRepository categoryRepository;

    private final Category category = new Category(1, "Consoles", "Game consoles");

    @Test
    void getAllCategoriesReturnsEveryCategory() {
        // arrange
        List<Category> categories = List.of(category, new Category(2, "Games", "Video games"));
        when(categoryRepository.findAll()).thenReturn(categories);
        // act
        List<Category> actual = categoryService.getAllCategories();
        // assert
        assertEquals(categories, actual);
    }

    @Test
    void getByIdReturnsCategory() {
        // arrange
        when(categoryRepository.findById(category.getCategoryId())).thenReturn(Optional.of(category));
        // act
        Optional<Category> actual = categoryService.getById(1);
        // assert
        assertEquals(Optional.of(category), actual);
    }

    @Test
    void getByIdReturnsEmptyWhenMissing() {
        // arrange
        int fakeId = 999;
        when(categoryRepository.findById(fakeId)).thenReturn(Optional.empty());
        // act
        Optional<Category> actual = categoryService.getById(fakeId);
        // assert
        assertTrue(actual.isEmpty());
    }

    @Test
    void createSavesCategory() {
        // arrange
        when(categoryRepository.save(category)).thenReturn(category);
        // act
        Category actual = categoryService.create(category);
        // assert
        assertEquals(category, actual);
        verify(categoryRepository).save(category);
    }

    @Test
    void updateChangesNameAndDescriptionButNotId() {
        // arrange
        Category changes = new Category(99, "Games", "Video games");
        when(categoryRepository.findById(1)).thenReturn(Optional.of(category));
        when(categoryRepository.save(any(Category.class))).thenAnswer(i -> i.getArgument(0));
        // act
        Optional<Category> actual = categoryService.update(1, changes);
        // assert
        assertTrue(actual.isPresent());
        assertEquals(1, actual.get().getCategoryId());
        assertEquals("Games", actual.get().getName());
        assertEquals("Video games", actual.get().getDescription());
    }

    @Test
    void updateReturnsEmptyWhenMissing() {
        // arrange
        when(categoryRepository.findById(999)).thenReturn(Optional.empty());
        // act
        Optional<Category> actual = categoryService.update(999, category);
        // assert
        assertTrue(actual.isEmpty());
    }

    @Test
    void deleteDeletesById() {
        // arrange, act
        categoryService.delete(1);
        // assert
        verify(categoryRepository).deleteById(1);
    }
}
