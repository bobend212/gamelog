package com.matkon.gamelog.infrastructure.config;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Schema;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
class StrictApiSchemaConverter implements ModelConverter {

    private static final List<String> STRICT_PACKAGES = List.of(
            "com.matkon.gamelog.api.admin",
            "com.matkon.gamelog.api.auth",
            "com.matkon.gamelog.api.common",
            "com.matkon.gamelog.api.game",
            "com.matkon.gamelog.api.movie",
            "com.matkon.gamelog.api.sync",
            "com.matkon.gamelog.api.tvshow",
            "com.matkon.gamelog.api.vodprovider");

    @Override
    public Schema resolve(AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
        Schema schema = chain.hasNext() ? chain.next().resolve(type, context, chain) : null;
        Class<?> modelClass = Json.mapper().constructType(type.getType()).getRawClass();
        Schema model = definedModel(schema, context);
        if (model == null || model.getProperties() == null || !isStrict(modelClass)) {
            return schema;
        }

        Map<String, Schema> properties = model.getProperties();
        properties.replaceAll((name, property) ->
                isNullable(modelClass, name) && !Boolean.TRUE.equals(property.getNullable()) ? nullable(property) : property);
        if (!modelClass.getSimpleName().endsWith("Request")) {
            properties.keySet().stream()
                    .filter(name -> model.getRequired() == null || !model.getRequired().contains(name))
                    .forEach(model::addRequiredItem);
        }
        return schema;
    }

    private static @Nullable Schema definedModel(@Nullable Schema schema, ModelConverterContext context) {
        if (schema == null || schema.get$ref() == null) {
            return schema;
        }
        String ref = schema.get$ref();
        return context.getDefinedModels().get(ref.substring(ref.lastIndexOf('/') + 1));
    }

    private static boolean isStrict(Class<?> modelClass) {
        return STRICT_PACKAGES.stream().anyMatch(modelClass.getPackageName()::startsWith);
    }

    private static boolean isNullable(Class<?> modelClass, String propertyName) {
        return Arrays.stream(modelClass.getDeclaredFields())
                .filter(field -> field.getName().equals(propertyName))
                .findFirst()
                .map(StrictApiSchemaConverter::isNullable)
                .orElse(false);
    }

    private static boolean isNullable(Field field) {
        return Optional.class.equals(field.getType())
                || field.getAnnotatedType().isAnnotationPresent(Nullable.class);
    }

    private static Schema nullable(Schema property) {
        if (property.get$ref() == null) {
            return property.nullable(true);
        }
        return new ComposedSchema().allOf(List.of(property)).nullable(true);
    }
}
