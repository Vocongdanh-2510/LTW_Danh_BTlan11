package vn.iotstar.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.CategoryDTO;
import vn.iotstar.entity.Category;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.service.CategoryService;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDTO> findAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryDTO findById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy danh mục với ID = " + id));
        return toDTO(category);
    }

    @Override
    @Transactional
    public CategoryDTO create(CategoryDTO dto) {
        String cleanName = dto.getName().trim();
        String slug = (dto.getSlug() != null && !dto.getSlug().isBlank())
                ? slugify(dto.getSlug())
                : slugify(cleanName);

        if (categoryRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Đường dẫn (slug) danh mục đã tồn tại: " + slug);
        }

        Category entity = Category.builder()
                .name(cleanName)
                .slug(slug)
                .description(dto.getDescription() != null ? dto.getDescription().trim() : "")
                .icon(dto.getIcon() != null && !dto.getIcon().isBlank() ? dto.getIcon().trim() : "📦")
                .build();
        return toDTO(categoryRepository.save(entity));
    }

    @Override
    @Transactional
    public CategoryDTO update(Long id, CategoryDTO dto) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy danh mục với ID = " + id));
        String cleanName = dto.getName().trim();
        String slug = (dto.getSlug() != null && !dto.getSlug().isBlank())
                ? slugify(dto.getSlug())
                : slugify(cleanName);

        categoryRepository.findBySlug(slug).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new IllegalArgumentException("Slug đã được sử dụng bởi danh mục khác: " + slug);
            }
        });

        existing.setName(cleanName);
        existing.setSlug(slug);
        existing.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : "");
        if (dto.getIcon() != null && !dto.getIcon().isBlank()) {
            existing.setIcon(dto.getIcon().trim());
        }
        return toDTO(categoryRepository.save(existing));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại."));
        long usedCount = productRepository.countByCategoryId(id);
        if (usedCount > 0) {
            throw new IllegalArgumentException("Không thể xóa danh mục đang chứa " + usedCount + " sản phẩm.");
        }
        categoryRepository.delete(existing);
    }

    private CategoryDTO toDTO(Category c) {
        return CategoryDTO.builder()
                .id(c.getId())
                .name(c.getName())
                .slug(c.getSlug())
                .description(c.getDescription())
                .icon(c.getIcon())
                .productCount(productRepository.countByCategoryId(c.getId()))
                .createdAt(c.getCreatedAt())
                .build();
    }

    private String slugify(String input) {
        String normalized = Normalizer.normalize(input.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized.isEmpty() ? "danh-muc" : normalized;
    }
}
