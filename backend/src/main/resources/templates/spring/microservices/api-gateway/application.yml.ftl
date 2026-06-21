server:
  port: ${gatewayPort?c}

spring:
  application:
    name: api-gateway
  cloud:
    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true
      routes:
<#if services?? && (services?size > 0)>
<#list services as svc>
        - id: ${svc.serviceName}
          uri: lb://${svc.serviceName?upper_case?replace("-", "-")}
          predicates:
<#assign paths = "">
<#list svc.tables as table>
  <#assign paths = paths + "/api/" + table.name + "/**,">
</#list>
<#if svc.serviceName == "user-service">
  <#assign paths = paths + "/api/auth/**,/api/admin/**,">
</#if>
<#if paths?ends_with(",")>
  <#assign paths = paths?substring(0, paths?length - 1)>
</#if>
            - Path=${paths}
</#list>
</#if>

eureka:
  client:
    service-url:
      defaultZone: http://localhost:${discoveryPort?c}/eureka/

management:
  endpoints:
    web:
      exposure:
        include: health,info,gateway
