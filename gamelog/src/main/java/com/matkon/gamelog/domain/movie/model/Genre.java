package com.matkon.gamelog.domain.movie.model;

import com.matkon.gamelog.domain.common.model.ContentLanguage;

public record Genre(Long id, String name, String nameEn) {

    public String name(ContentLanguage language) {
        return language == ContentLanguage.ORIGINAL && nameEn != null ? nameEn : name;
    }
}
