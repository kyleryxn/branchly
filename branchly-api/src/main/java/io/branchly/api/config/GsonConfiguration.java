package io.branchly.api.config;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.springframework.boot.gson.autoconfigure.GsonBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.function.Function;

@Configuration
public class GsonConfiguration {

    @Bean
    public GsonBuilderCustomizer javaTimeAdapters() {
        return builder -> builder
                .registerTypeAdapter(LocalDate.class, isoString(LocalDate::toString, LocalDate::parse))
                .registerTypeAdapter(Instant.class, isoString(Instant::toString, Instant::parse))
                .setPrettyPrinting();
    }

    private static <T> TypeAdapter<T> isoString(Function<T, String> format, Function<String, T> parse) {
        return new TypeAdapter<T>() {

            @Override
            public void write(JsonWriter out, T value) throws IOException {
                out.value(format.apply(value));
            }

            @Override
            public T read(JsonReader in) throws IOException {
                return parse.apply(in.nextString());
            }

        }.nullSafe();
    }

}
