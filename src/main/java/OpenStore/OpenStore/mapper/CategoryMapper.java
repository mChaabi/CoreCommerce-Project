package OpenStore.OpenStore.mapper;
import OpenStore.OpenStore.dto.CategoryDtos;
import OpenStore.OpenStore.entity.Category;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class CategoryMapper {

    public Category toEntity(CategoryDtos.CategoryRequest request) {
        return Category.builder()
                .name(request.name().trim())
                .slug(request.slug().trim().toLowerCase(Locale.ROOT))
                .build();
    }

    public void updateEntity(CategoryDtos.CategoryRequest request, Category category) {
        category.setName(request.name().trim());
        category.setSlug(request.slug().trim().toLowerCase(Locale.ROOT));
    }

    public CategoryDtos.CategoryResponse toResponse(Category category) {
        return new CategoryDtos.CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug()
        );
    }
}
