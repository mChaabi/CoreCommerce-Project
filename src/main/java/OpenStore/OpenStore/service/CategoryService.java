package OpenStore.OpenStore.service;

import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.entity.Category;
import OpenStore.OpenStore.exception.DuplicateResourceException;
import OpenStore.OpenStore.exception.ResourceNotFoundException;
import OpenStore.OpenStore.mapper.CategoryMapper;
import OpenStore.OpenStore.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public List<CategoryDtos.CategoryResponse> findAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    public CategoryDtos.CategoryResponse findById(Long id) {
        Category category = getCategoryEntity(id);
        return categoryMapper.toResponse(category);
    }

    @Transactional
    public CategoryDtos.CategoryResponse create(CategoryDtos.CategoryRequest request) {
        String normalizedName = request.name().trim();
        String normalizedSlug = request.slug().trim().toLowerCase(Locale.ROOT);

        if (categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Category already exists with name: " + normalizedName);
        }
        if (categoryRepository.findBySlug(normalizedSlug).isPresent()) {
            throw new DuplicateResourceException("Category already exists with slug: " + normalizedSlug);
        }

        Category saved = categoryRepository.save(categoryMapper.toEntity(request));
        return categoryMapper.toResponse(saved);
    }

    @Transactional
    public CategoryDtos.CategoryResponse update(Long id, CategoryDtos.CategoryRequest request) {
        Category category = getCategoryEntity(id);
        String normalizedName = request.name().trim();
        String normalizedSlug = request.slug().trim().toLowerCase(Locale.ROOT);

        if (!category.getName().equalsIgnoreCase(normalizedName)
                && categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Category already exists with name: " + normalizedName);
        }

        categoryRepository.findBySlug(normalizedSlug)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Category already exists with slug: " + normalizedSlug);
                });

        categoryMapper.updateEntity(request, category);
        return categoryMapper.toResponse(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = getCategoryEntity(id);
        categoryRepository.delete(category);
    }

    public Category getCategoryEntity(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
    }
}
