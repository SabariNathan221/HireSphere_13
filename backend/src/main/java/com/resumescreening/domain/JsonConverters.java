package com.resumescreening.domain;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumescreening.core.Model;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** JSON columns for the structured records. */
public final class JsonConverters {
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private JsonConverters() {
    }

    private abstract static class Json<T> implements AttributeConverter<T, String> {
        private final Class<T> type;

        Json(Class<T> type) {
            this.type = type;
        }

        @Override
        public String convertToDatabaseColumn(T value) {
            try {
                return value == null ? null : MAPPER.writeValueAsString(value);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Cannot serialise " + type.getSimpleName(), e);
            }
        }

        @Override
        public T convertToEntityAttribute(String data) {
            try {
                return data == null || data.isBlank() ? null : MAPPER.readValue(data, type);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Cannot parse " + type.getSimpleName(), e);
            }
        }
    }

    @Converter
    public static class ProfileJson extends Json<Model.Profile> {
        public ProfileJson() {
            super(Model.Profile.class);
        }
    }

    @Converter
    public static class EvaluationJson extends Json<Model.Evaluation> {
        public EvaluationJson() {
            super(Model.Evaluation.class);
        }
    }

    @Converter
    public static class RequirementsJson extends Json<Model.Requirements> {
        public RequirementsJson() {
            super(Model.Requirements.class);
        }
    }
}
