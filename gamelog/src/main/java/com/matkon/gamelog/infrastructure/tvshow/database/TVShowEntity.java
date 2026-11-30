package com.matkon.gamelog.infrastructure.tvshow.database;

import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.infrastructure.common.database.VodProviderEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.TenantId;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@DynamicUpdate
@Table(name = "tv_shows")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class TVShowEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @TenantId
    private Long userId;

    private Long tmdbId;
    private String name;
    private String originalName;
    private LocalDate firstAirDate;
    private int numberOfEpisodes;
    private int numberOfSeasons;
    private String posterPath;
    private LocalDate lastAirDate;
    private String status;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @Enumerated(EnumType.STRING)
    private TrackingType trackingType;

    @OneToMany(mappedBy = "tvShow", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seasonNumber ASC")
    private Set<SeasonEntity> seasons = new HashSet<>();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "tv_show_vod_providers",
            joinColumns = @JoinColumn(name = "tv_show_id"),
            inverseJoinColumns = @JoinColumn(name = "provider_id"))
    private Set<VodProviderEntity> vodProviders = new HashSet<>();

    @Embedded
    @AttributeOverride(name = "seasonNumber", column = @Column(name = "last_episode_to_air_season"))
    @AttributeOverride(name = "episodeNumber", column = @Column(name = "last_episode_to_air_number"))
    @AttributeOverride(name = "airDate", column = @Column(name = "last_episode_to_air_date"))
    private ScheduledEpisodeEmbeddable lastEpisodeToAir;

    @Embedded
    @AttributeOverride(name = "seasonNumber", column = @Column(name = "next_episode_to_air_season"))
    @AttributeOverride(name = "episodeNumber", column = @Column(name = "next_episode_to_air_number"))
    @AttributeOverride(name = "airDate", column = @Column(name = "next_episode_to_air_date"))
    private ScheduledEpisodeEmbeddable nextEpisodeToAir;

    public void addSeason(SeasonEntity seasonEntity) {
        seasons.add(seasonEntity);
        seasonEntity.setTvShow(this);
        seasonEntity.setUserId(userId);
    }
}