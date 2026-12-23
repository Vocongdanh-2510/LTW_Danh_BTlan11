package vn.iotstar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.iotstar.entity.Product;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByUserIdOrderByIdDesc(Long userId);
    List<Product> findByCategoryIdOrderByIdDesc(Long categoryId);
    long countByCategoryId(Long categoryId);

    @Query("""
            select p from Product p
            left join p.category c
            where (:categoryId is null or c.id = :categoryId)
              and (:keyword is null or :keyword = '' or lower(p.name) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(p.description, '')) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(p.sku, '')) like lower(concat('%', :keyword, '%')))
            order by p.id desc
            """)
    List<Product> searchCatalog(@Param("categoryId") Long categoryId, @Param("keyword") String keyword);
}
