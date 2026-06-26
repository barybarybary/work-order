package com.itheima.workorder1.config;

import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.io.HttpClientConnectionManager;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.core5.ssl.SSLContexts;
import org.apache.hc.core5.util.Timeout;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;

import javax.net.ssl.SSLContext;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;

/**
 * 自定义 HTTP 客户端配置
 * 使用 Apache HttpClient 5 替代 JDK HttpClient，避免 Connection Reset
 */
@Configuration
public class HttpClientConfig {

    @Bean
    public RestClientCustomizer restClientCustomizer() throws NoSuchAlgorithmException, KeyStoreException, KeyManagementException {
        // 信任所有证书（生产环境请用正规 SSL）
        SSLContext sslContext = SSLContexts.custom()
                .loadTrustMaterial(null, (chain, authType) -> true)
                .build();

        HttpClientConnectionManager connManager = PoolingHttpClientConnectionManagerBuilder.create()
                .setSSLSocketFactory(SSLConnectionSocketFactoryBuilder.create()
                        .setSslContext(sslContext)
                        .setHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                        .build())
                .build();

        var httpClient = HttpClientBuilder.create()
                .setConnectionManager(connManager)
                .build();

        var requestFactory = new HttpComponentsClientHttpRequestFactory(httpClient);
        requestFactory.setConnectTimeout(java.time.Duration.ofSeconds(30));
        requestFactory.setConnectionRequestTimeout(java.time.Duration.ofSeconds(30));

        return restClientBuilder -> restClientBuilder
                .requestFactory(requestFactory);
    }
}
