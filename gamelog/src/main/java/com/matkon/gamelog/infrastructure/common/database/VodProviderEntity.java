package com.matkon.gamelog.infrastructure.common.database;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "vod_providers")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class VodProviderEntity {

    @Id
    private Long id;
    private String name;
    private String logoPath;
    private boolean subscribed;
}
