package vn.iotstar.service;

import vn.iotstar.dto.ProductDTO;

import java.util.List;

public interface ProductService {
    List<ProductDTO> findAll();

    ProductDTO create(ProductDTO dto, Long userId);

    void delete(Long id);
}
