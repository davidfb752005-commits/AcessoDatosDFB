
package com.dfb.aad.service;

import com.dfb.aad.model.Sale;
import com.dfb.aad.model.SaleDetail;
import com.dfb.aad.repository.SaleRepository;
import com.dfb.aad.repository.StoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SaleService {

    private final StoreRepository storeRepository;
    private final SaleRepository saleRepository;

    public SaleService(StoreRepository storeRepository,
                       SaleRepository saleRepository) {
        this.storeRepository = storeRepository;
        this.saleRepository = saleRepository;
    }

    @Transactional
    public Sale processSale(Integer storeId, List<SaleDetail> details) {

        if (details == null || details.isEmpty()) {
            throw new IllegalArgumentException(
                    "La venta debe contener al menos un detalle"
            );
        }

        if (storeRepository.findById(storeId) == null) {
            throw new IllegalArgumentException(
                    "La tienda no existe: " + storeId
            );
        }

        BigDecimal total = details.stream()
                .map(detail -> {

                    if (detail.quantity() == null
                            || detail.quantity() <= 0
                            || detail.unitPrice() == null
                            || detail.unitPrice().compareTo(BigDecimal.ZERO) <= 0) {

                        throw new IllegalArgumentException(
                                "Cantidad y precio deben ser mayores que cero"
                        );
                    }

                    return detail.unitPrice()
                            .multiply(BigDecimal.valueOf(detail.quantity()));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Sale sale = saleRepository.createHeader(
                Sale.builder()
                        .storeId(storeId)
                        .total(total)
                        .build()
        );

        for (SaleDetail detail : details) {

            SaleDetail persistedDetail = SaleDetail.builder()
                    .saleId(sale.id())
                    .productId(detail.productId())
                    .quantity(detail.quantity())
                    .unitPrice(detail.unitPrice())
                    .build();

            saleRepository.createDetail(persistedDetail);
        }

        return sale;
    }

    public BigDecimal getTotalSalesByStore(Integer storeId) {
        return saleRepository.calculateTotalSalesByStore(storeId);
    }
}
