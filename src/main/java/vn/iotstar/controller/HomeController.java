package vn.iotstar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import vn.iotstar.service.CategoryService;
import vn.iotstar.service.ProductService;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final CategoryService categoryService;
    private final ProductService productService;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("featuredProducts", productService.findAll().stream().limit(6).toList());
        model.addAttribute("activeNav", "home");
        return "store-home";
    }

    @GetMapping("/shop")
    public String shop(@RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) String sort,
                       Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("products", productService.search(categoryId, q, sort));
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", q != null ? q : "");
        model.addAttribute("selectedSort", sort != null ? sort : "newest");
        model.addAttribute("activeNav", "shop");
        return "shop";
    }

    @GetMapping("/shop/products/{id}")
    public String productDetail(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.findById(id));
        model.addAttribute("relatedProducts", productService.findAll().stream()
                .filter(p -> !p.getId().equals(id))
                .limit(4)
                .toList());
        model.addAttribute("activeNav", "shop");
        return "product-detail";
    }

    @GetMapping("/cart")
    public String cart(Model model) {
        model.addAttribute("activeNav", "cart");
        return "cart";
    }

    @GetMapping("/support")
    public String support(@RequestParam(required = false) Long productId,
                          @RequestParam(required = false) String roomCode,
                          Model model) {
        model.addAttribute("activeNav", "support");
        if (productId != null) {
            try {
                model.addAttribute("linkedProduct", productService.findById(productId));
            } catch (IllegalArgumentException ignored) {
                // ignore invalid productId query param
            }
        }
        model.addAttribute("initialRoomCode", roomCode != null ? roomCode : "");
        return "support";
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        model.addAttribute("activeNav", "admin");
        return "admin";
    }

    @GetMapping("/jwt-lab")
    public String jwtLab(Model model) {
        model.addAttribute("activeNav", "jwt-lab");
        return "index";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("activeNav", "login");
        return "auth";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("activeNav", "login");
        model.addAttribute("defaultTab", "register");
        return "auth";
    }
}
