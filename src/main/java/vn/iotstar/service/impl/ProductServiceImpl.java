package vn.iotstar.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.ProductDTO;
import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.ProductMapper;
import vn.iotstar.repository.CartItemRepository;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.ProductService;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> findAll() {
        return productRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(productMapper::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> search(Long categoryId, String keyword, String sort) {
        String trimmed = keyword != null ? keyword.trim() : null;
        List<ProductDTO> list = new java.util.ArrayList<>(
                productRepository.searchCatalog(categoryId, trimmed)
                        .stream()
                        .map(productMapper::toDTO)
                        .toList()
        );
        if ("price_asc".equalsIgnoreCase(sort)) {
            list.sort(Comparator.comparing(ProductDTO::getPrice));
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            list.sort(Comparator.comparing(ProductDTO::getPrice).reversed());
        } else if ("name_asc".equalsIgnoreCase(sort)) {
            list.sort(Comparator.comparing(ProductDTO::getName, String.CASE_INSENSITIVE_ORDER));
        }
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO findById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm với ID = " + id));
        return productMapper.toDTO(product);
    }

    @Override
    @Transactional
    public ProductDTO create(ProductDTO dto, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy user."));
        Product product = productMapper.toEntity(dto);
        product.setUser(user);
        if (product.getStockQuantity() == null) {
            product.setStockQuantity(10);
        }
        if (dto.getCategoryId() != null) {
            Category cat = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại."));
            product.setCategory(cat);
        }
        return productMapper.toDTO(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductDTO update(Long id, ProductDTO dto) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại."));
        existing.setName(dto.getName().trim());
        existing.setSku(dto.getSku() != null ? dto.getSku().trim() : null);
        existing.setDescription(dto.getDescription());
        existing.setPrice(dto.getPrice());
        existing.setStockQuantity(dto.getStockQuantity() != null ? dto.getStockQuantity() : existing.safeStock());
        if (dto.getImageUrl() != null && !dto.getImageUrl().isBlank()) {
            existing.setImageUrl(dto.getImageUrl().trim());
        }
        if (dto.getCategoryId() != null) {
            Category cat = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại."));
            existing.setCategory(cat);
        } else {
            existing.setCategory(null);
        }
        return productMapper.toDTO(productRepository.save(existing));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new IllegalArgumentException("Sản phẩm không tồn tại.");
        }
        cartItemRepository.deleteByProductId(id);
        productRepository.deleteById(id);
    }
}
