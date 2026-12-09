package com.aicoach.controller;

import com.aicoach.dto.ProductPulseResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    @GetMapping("/pulse")
    public ProductPulseResponse pulse() {
        return new ProductPulseResponse(null, List.of(), "unavailable", null);
    }
}
