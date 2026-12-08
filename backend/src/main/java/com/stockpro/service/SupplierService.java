package com.stockpro.service;

import com.stockpro.dto.ProcurementDtos.*;
import com.stockpro.entity.Product;
import com.stockpro.entity.Supplier;
import com.stockpro.entity.SupplierProduct;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.ProductRepository;
import com.stockpro.repository.SupplierProductRepository;
import com.stockpro.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final SupplierProductRepository supplierProductRepository;
    private final ProductRepository productRepository;

    public List<SupplierDto> getAllSuppliers() {
        return supplierRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional
    public SupplierDto createSupplier(SupplierRequest request) {
        if (supplierRepository.existsByNameIgnoreCase(request.getName().trim())) {
            throw new BusinessValidationException("Supplier already exists: " + request.getName());
        }
        Supplier supplier = Supplier.builder()
                .name(request.getName().trim())
                .contactPerson(request.getContactPerson())
                .email(request.getEmail().trim())
                .phone(request.getPhone())
                .address(request.getAddress())
                .active(true)
                .build();
        return toDto(supplierRepository.save(supplier));
    }

    @Transactional
    public SupplierDto updateSupplier(Long id, SupplierRequest request) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + id));
        supplier.setName(request.getName().trim());
        supplier.setContactPerson(request.getContactPerson());
        supplier.setEmail(request.getEmail().trim());
        supplier.setPhone(request.getPhone());
        supplier.setAddress(request.getAddress());
        return toDto(supplierRepository.save(supplier));
    }

    public List<SupplierProductDto> getSupplierProducts(Long supplierId) {
        return supplierProductRepository.findBySupplierId(supplierId).stream()
                .map(this::toProductMapDto)
                .toList();
    }

    @Transactional
    public SupplierProductDto mapProduct(Long supplierId, SupplierProductRequest request) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + supplierId));
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.getProductId()));

        SupplierProduct mapping = supplierProductRepository
                .findBySupplierIdAndProductId(supplierId, product.getId())
                .orElseGet(() -> SupplierProduct.builder().supplier(supplier).product(product).build());

        mapping.setSupplyPrice(request.getSupplyPrice());
        mapping.setLeadTimeDays(request.getLeadTimeDays() != null ? request.getLeadTimeDays() : 5);
        return toProductMapDto(supplierProductRepository.save(mapping));
    }

    private SupplierDto toDto(Supplier s) {
        return SupplierDto.builder()
                .id(s.getId())
                .name(s.getName())
                .contactPerson(s.getContactPerson())
                .email(s.getEmail())
                .phone(s.getPhone())
                .address(s.getAddress())
                .active(s.isActive())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private SupplierProductDto toProductMapDto(SupplierProduct sp) {
        return SupplierProductDto.builder()
                .id(sp.getId())
                .supplierId(sp.getSupplier().getId())
                .supplierName(sp.getSupplier().getName())
                .productId(sp.getProduct().getId())
                .productSku(sp.getProduct().getSku())
                .productName(sp.getProduct().getName())
                .supplyPrice(sp.getSupplyPrice())
                .leadTimeDays(sp.getLeadTimeDays())
                .build();
    }
}
