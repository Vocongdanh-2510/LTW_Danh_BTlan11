package vn.iotstar.service;

import vn.iotstar.dto.ProductDTO;

import java.util.List;

public interface ProductService {
    List<ProductDTO> findAll();
    List<ProductDTO> search(Long categoryId, String keyword, String sort);
    ProductDTO findById(Long id);
    ProductDTO create(ProductDTO dto, Long userId);
    ProductDTO update(Long id, ProductDTO dto);
    void delete(Long id);
}
