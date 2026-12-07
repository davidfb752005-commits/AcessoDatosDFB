
package com.dfb.aad.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Sale(
        Integer id,
        Integer storeId,
        LocalDateTime saleDate,
        BigDecimal total
) {

 public static Builder builder() {
  return new Builder();
 }

 public static class Builder {

  private Integer id;
  private Integer storeId;
  private LocalDateTime saleDate;
  private BigDecimal total;

  public Builder id(Integer v) {
   id = v;
   return this;
  }

  public Builder storeId(Integer v) {
   storeId = v;
   return this;
  }

  public Builder saleDate(LocalDateTime v) {
   saleDate = v;
   return this;
  }

  public Builder total(BigDecimal v) {
   total = v;
   return this;
  }

  public Sale build() {
   return new Sale(id, storeId, saleDate, total);
  }
 }
}
