package fr.iolabs.leaf.common;

import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.TimeZone;

import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;

@Configuration
public class LeafJacksonConfig {

	@Bean
	public Jackson2ObjectMapperBuilderCustomizer leafUtcDates() {
		return builder -> {
			builder.timeZone(TimeZone.getTimeZone("UTC"));
			builder.featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
			builder.serializerByType(ZonedDateTime.class, new JsonSerializer<ZonedDateTime>() {
				@Override
				public void serialize(ZonedDateTime value, JsonGenerator generator, SerializerProvider serializers)
						throws IOException {
					generator.writeString(DateTimeFormatter.ISO_INSTANT.format(value));
				}
			});
		};
	}
}
