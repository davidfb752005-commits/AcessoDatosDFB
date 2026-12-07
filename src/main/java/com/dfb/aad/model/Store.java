
package com.dfb.aad.model;

public record Store(
        Integer id,
        String code,
        String name,
        String country,
        String region
) {

 public static Builder builder() {
  return new Builder();
 }

 public static class Builder {

  private Integer id;
  private String code;
  private String name;
  private String country;
  private String region;

  public Builder id(Integer v) {
   id = v;
   return this;
  }

  public Builder code(String v) {
   code = v;
   return this;
  }

  public Builder name(String v) {
   name = v;
   return this;
  }

  public Builder country(String v) {
   country = v;
   return this;
  }

  public Builder region(String v) {
   region = v;
   return this;
  }

  public Store build() {
   return new Store(id, code, name, country, region);
  }
 }
}
