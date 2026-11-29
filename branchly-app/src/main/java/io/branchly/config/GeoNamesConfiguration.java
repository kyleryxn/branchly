package io.branchly.config;

import io.branchly.domain.port.PlaceDirectory;
import io.branchly.geonames.GeoNamesPlaceDirectory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/** Registers the GeoNames adapter as the {@link PlaceDirectory}. */
@Configuration
class GeoNamesConfiguration {

    /** How long to wait for GeoNames before telling the user it can't be reached. */
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    /**
     * Registers the GeoNames place directory. Without a username it still starts, and every search
     * explains how to set one up.
     *
     * @param http     Spring's client builder, with the app's message converters and observability
     * @param baseUrl  GeoNames' web service address, from {@code branchly.geonames.base-url}
     * @param username the GeoNames account, from {@code branchly.geonames.username}; may be blank
     * @return the place directory
     */
    @Bean
    PlaceDirectory placeDirectory(RestClient.Builder http,
                                  @Value("${branchly.geonames.base-url}") String baseUrl,
                                  @Value("${branchly.geonames.username:}") String username) {
        RestClient client = http.clone()
                .baseUrl(baseUrl)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(TIMEOUT, TIMEOUT)))
                .build();

        return new GeoNamesPlaceDirectory(client, username);
    }

}
