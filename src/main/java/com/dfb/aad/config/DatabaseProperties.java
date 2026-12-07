package com.dfb.aad.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix="database")
public class DatabaseProperties {
 private String url, username, password, driverClassName;
 public String getUrl(){return url;} public void setUrl(String v){url=v;}
 public String getUsername(){return username;} public void setUsername(String v){username=v;}
 public String getPassword(){return password;} public void setPassword(String v){password=v;}
 public String getDriverClassName(){return driverClassName;} public void setDriverClassName(String v){driverClassName=v;}
}
