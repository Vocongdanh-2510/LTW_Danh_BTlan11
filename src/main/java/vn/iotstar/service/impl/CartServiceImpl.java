package vn.iotstar.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.dto.CartItemDTO;
import vn.iotstar.dto.CartSummaryDTO;
import vn.iotstar.entity.CartItem;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.User;
import vn.iotstar.repository.CartItemRepository;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.service.CartService;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public CartSummaryDTO getCart(Long userId) {
        List<CartItem> entities = cartItemRepository.findByUserIdOrderByAddedAtDesc(userId);
        List<CartItemDTO> items = entities.stream().map(this::toDTO).toList();
        int totalQty = items.stream().mapToInt(CartItemDTO::getQuantity).sum();
        BigDecimal grandTotal = items.stream()
                .map(CartItemDTO::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartSummaryDTO.builder()
                .items(items)
                .totalItems(items.size())
                .totalQuantity(totalQty)
                .grandTotal(grandTotal)
                .build();
    }

    @Override
    @Transactional
    public CartSummaryDTO addItem(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElseGet(() -> CartItem.builder().user(user).product(product).quantity(0).build());

        int nextQty = item.getQuantity() + quantity;
        if (product.safeStock() > 0 && nextQty > product.safeStock()) {
            nextQty = product.safeStock();
        }
        item.setQuantity(nextQty);
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Override
    @Transactional
    public CartSummaryDTO updateQuantity(Long userId, Long productId, int quantity) {
        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không có trong giỏ hàng."));
        if (quantity <= 0) {
            cartItemRepository.delete(item);
        } else {
            int stock = item.getProduct().safeStock();
            item.setQuantity(stock > 0 ? Math.min(quantity, stock) : quantity);
            cartItemRepository.save(item);
        }
        return getCart(userId);
    }

    @Override
    @Transactional
    public CartSummaryDTO removeItem(Long userId, Long productId) {
        cartItemRepository.findByUserIdAndProductId(userId, productId)
                .ifPresent(cartItemRepository::delete);
        return getCart(userId);
    }

    @Override
    @Transactional
    public void clearCart(Long userId) {
        cartItemRepository.deleteByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public int getTotalQuantity(Long userId) {
        if (userId == null) return 0;
        return cartItemRepository.sumQuantityByUserId(userId);
    }

    private CartItemDTO toDTO(CartItem item) {
        Product p = item.getProduct();
        BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return CartItemDTO.builder()
                .id(item.getId())
                .productId(p.getId())
                .productName(p.getName())
                .productSku(p.getSku())
                .productImageUrl(p.getImageUrl())
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : "Chưa phân loại")
                .unitPrice(p.getPrice())
                .quantity(item.getQuantity())
                .stockQuantity(p.safeStock())
                .lineTotal(lineTotal)
                .build();
    }
}
