
package com.dfb.aad.model;

import java.math.BigDecimal;

public record Product(
        Integer id,
        String sku,
        String name,
        BigDecimal price
) {

 public static Builder builder() {
  return new Builder();
 }

 public static class Builder {

  private Integer id;
  private String sku;
  private String name;
  private BigDecimal price;

  public Builder id(Integer v) {
   id = v;
   return this;
  }

  public Builder sku(String v) {
   sku = v;
   return this;
  }

  public Builder name(String v) {
   name = v;
   return this;
  }

  public Builder price(BigDecimal v) {
   price = v;
   return this;
  }

  public Product build() {
   return new Product(id, sku, name, price);
  }
 }
}
