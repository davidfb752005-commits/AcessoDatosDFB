
package com.dfb.aad.model;

import java.math.BigDecimal;

public record SaleDetail(
        Integer saleId,
        Integer productId,
        Integer quantity,
        BigDecimal unitPrice
) {

 public static Builder builder() {
  return new Builder();
 }

 public static class Builder {

  private Integer saleId;
  private Integer productId;
  private Integer quantity;
  private BigDecimal unitPrice;

  public Builder saleId(Integer v) {
   saleId = v;
   return this;
  }

  public Builder productId(Integer v) {
   productId = v;
   return this;
  }

  public Builder productId(Long v) {
   productId = v == null ? null : Math.toIntExact(v);
   return this;
  }

  public Builder quantity(Integer v) {
   quantity = v;
   return this;
  }

  public Builder unitPrice(BigDecimal v) {
   unitPrice = v;
   return this;
  }

  public SaleDetail build() {
   return new SaleDetail(saleId, productId, quantity, unitPrice);
  }
 }
}
