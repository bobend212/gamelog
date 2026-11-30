package com.matkon.gamelog.api.sync;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class FieldChange {
    private String title;
    private String fieldName;
    private @Nullable String oldValue;
    private @Nullable String newValue;
}