package com.matkon.gamelog.domain.game.model;

public record TimeToBeat(
        Integer mainStory,
        Integer mainExtras,
        Integer completionist,
        int submissions
) {}
