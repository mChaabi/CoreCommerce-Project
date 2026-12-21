package OpenStore.OpenStore.controller.api;

import OpenStore.OpenStore.dto.ProductDtos;
import OpenStore.OpenStore.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardApiController {

    private final ProductService productService;

    @GetMapping("/products")
    public List<ProductDtos.ProductResponse> getAllProducts() {
        return productService.findAllActive(); // or map each Product -> ProductDtos.ProductResponse
    }
}