package com.matkon.gamelog.infrastructure.integration.igdb;

import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameDetails;
import com.matkon.gamelog.domain.game.model.GameVideo;
import com.matkon.gamelog.domain.game.model.PlatformReleaseDates;
import com.matkon.gamelog.domain.game.model.ReleaseInfo;
import com.matkon.gamelog.domain.game.model.TimeToBeat;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbArtwork;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbCover;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbGame;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbGameDetails;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbInvolvedCompany;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbName;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbReleaseDate;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbFinalReleaseDate;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbReleaseDateStatus;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbReleaseStatus;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbScreenshot;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbTimeToBeat;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbVideo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Mapper(componentModel = "spring")
public interface IgdbMapper {

    int MAX_MEDIA = 12;
    int MAX_HOURS_TO_BEAT = 500;
    int KEY_ART_WITHOUT_LOGO = 2;

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "igdbId", source = "id")
    @Mapping(target = "title", source = "name")
    @Mapping(target = "releaseDate", source = "releaseDates", qualifiedByName = "mapFinalGameReleaseDate")
    @Mapping(target = "imageUrl", source = "cover", qualifiedByName = "mapImageUrl")
    Game magIgdbGameResponseToGame(IgdbGame source);

    @Mapping(target = "igdbUrl", source = "url")
    @Mapping(target = "igdbLastUpdated", source = "updatedAt", qualifiedByName = "mapToLocalDate")
    @Mapping(target = "additionalImageUrl", source = ".", qualifiedByName = "mapHeroImage")
    @Mapping(target = "releaseDates", source = "releaseDates", qualifiedByName = "mapReleaseDates")
    @Mapping(target = "genres", source = "genres", qualifiedByName = "mapNames")
    @Mapping(target = "themes", source = "themes", qualifiedByName = "mapNames")
    @Mapping(target = "gameModes", source = "gameModes", qualifiedByName = "mapNames")
    @Mapping(target = "perspectives", source = "playerPerspectives", qualifiedByName = "mapNames")
    @Mapping(target = "developers", source = "involvedCompanies", qualifiedByName = "mapDevelopers")
    @Mapping(target = "publishers", source = "involvedCompanies", qualifiedByName = "mapPublishers")
    @Mapping(target = "trailerKey", source = "videos", qualifiedByName = "mapTrailerKey")
    @Mapping(target = "videos", source = "videos", qualifiedByName = "mapVideos")
    @Mapping(target = "screenshots", source = "screenshots", qualifiedByName = "mapScreenshots")
    @Mapping(target = "timeToBeat", ignore = true)
    GameDetails mapIgdbGameDetailsDtoToGameDetails(IgdbGameDetails igdbGameDetails);

    default TimeToBeat mapTimeToBeat(IgdbTimeToBeat timeToBeat) {
        if (timeToBeat == null) {
            return null;
        }
        Integer mainStory = hours(timeToBeat.hastily());
        Integer mainExtras = hours(timeToBeat.normally());
        Integer completionist = hours(timeToBeat.completely());
        List<Integer> known = Stream.of(mainStory, mainExtras, completionist).filter(Objects::nonNull).toList();
        boolean plausible = !known.isEmpty()
                && known.stream().allMatch(h -> h <= MAX_HOURS_TO_BEAT)
                && IntStream.range(1, known.size()).allMatch(i -> known.get(i - 1) <= known.get(i));
        if (!plausible) {
            return null;
        }
        return new TimeToBeat(mainStory, mainExtras, completionist,
                timeToBeat.count() == null ? 0 : timeToBeat.count());
    }

    @Named("hours")
    static Integer hours(Long seconds) {
        return seconds == null || seconds <= 0 ? null : (int) Math.max(1, Math.round(seconds / 3600.0));
    }

    @Named("mapHeroImage")
    default String mapHeroImage(IgdbGameDetails details) {
        Stream<String> keyArt = Stream.ofNullable(details.getArtworks())
                .flatMap(List::stream)
                .filter(artwork -> Objects.equals(artwork.artworkType(), KEY_ART_WITHOUT_LOGO))
                .map(IgdbArtwork::imageId);
        Stream<String> screenshots = Stream.ofNullable(details.getScreenshots())
                .flatMap(List::stream)
                .map(IgdbScreenshot::imageId);
        return Stream.concat(keyArt, screenshots)
                .filter(Objects::nonNull)
                .findFirst()
                .map(IgdbMapper::imageUrl)
                .orElse(null);
    }

    @Named("mapScreenshots")
    default List<String> mapScreenshots(List<IgdbScreenshot> screenshots) {
        return Stream.ofNullable(screenshots)
                .flatMap(List::stream)
                .map(IgdbScreenshot::imageId)
                .filter(Objects::nonNull)
                .limit(MAX_MEDIA)
                .map(IgdbMapper::imageUrl)
                .toList();
    }

    @Named("mapNames")
    default List<String> mapNames(List<IgdbName> names) {
        return Stream.ofNullable(names)
                .flatMap(List::stream)
                .map(IgdbName::name)
                .filter(Objects::nonNull)
                .toList();
    }

    @Named("mapDevelopers")
    default List<String> mapDevelopers(List<IgdbInvolvedCompany> companies) {
        return companyNames(companies, IgdbInvolvedCompany::developer);
    }

    @Named("mapPublishers")
    default List<String> mapPublishers(List<IgdbInvolvedCompany> companies) {
        return companyNames(companies, IgdbInvolvedCompany::publisher);
    }

    static List<String> companyNames(List<IgdbInvolvedCompany> companies, Predicate<IgdbInvolvedCompany> role) {
        return Stream.ofNullable(companies)
                .flatMap(List::stream)
                .filter(role)
                .map(IgdbInvolvedCompany::company)
                .filter(Objects::nonNull)
                .map(IgdbName::name)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    @Named("mapVideos")
    default List<GameVideo> mapVideos(List<IgdbVideo> videos) {
        return playableNewestFirst(videos)
                .limit(MAX_MEDIA)
                .map(video -> new GameVideo(video.videoId(), video.name()))
                .toList();
    }

    @Named("mapTrailerKey")
    default String mapTrailerKey(List<IgdbVideo> videos) {
        List<IgdbVideo> playable = playableNewestFirst(videos).toList();
        return Stream.of("launch trailer", "trailer")
                .flatMap(phrase -> playable.stream().filter(video -> nameContains(video, phrase)))
                .findFirst()
                .or(() -> playable.stream().findFirst())
                .map(IgdbVideo::videoId)
                .orElse(null);
    }

    static Stream<IgdbVideo> playableNewestFirst(List<IgdbVideo> videos) {
        return Stream.ofNullable(videos)
                .flatMap(List::stream)
                .filter(video -> video.videoId() != null)
                .sorted(Comparator.comparing(IgdbVideo::id, Comparator.nullsLast(Comparator.reverseOrder())));
    }

    static boolean nameContains(IgdbVideo video, String phrase) {
        return video.name() != null && video.name().toLowerCase().contains(phrase);
    }

    @Named("imageUrl")
    static String imageUrl(String imageId) {
        return "https://images.igdb.com/igdb/image/upload/t_1080p/" + imageId + ".jpg";
    }

    @Named("mapReleaseDates")
    default List<PlatformReleaseDates> mapReleaseDates(List<IgdbReleaseDate> dates) {
        if (dates == null || dates.isEmpty()) {
            return List.of();
        }

        return dates.stream()
                .filter(d ->
                        d.getDate() != null
                                && d.getPlatform() != null
                                && d.getPlatform().getName() != null
                )
                .collect(Collectors.groupingBy(
                        d -> d.getPlatform().getName()
                ))
                .entrySet()
                .stream()
                .map(entry -> new PlatformReleaseDates(
                        entry.getKey(),
                        entry.getValue().stream()
                                .map(this::mapReleaseInfo)
                                .sorted(Comparator.comparing(ReleaseInfo::date))
                                .toList()
                ))
                .sorted(Comparator.comparing(
                        PlatformReleaseDates::platform
                ))
                .toList();
    }

    default ReleaseInfo mapReleaseInfo(IgdbReleaseDate d) {
        return new ReleaseInfo(
                Instant.ofEpochSecond(d.getDate())
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate(),
                mapStatus(d.getStatus())
        );
    }

    default String mapStatus(IgdbReleaseStatus status) {
        if (status == null || status.getName() == null) {
            return "UNKNOWN";
        }

        return status.getName()
                .toUpperCase()
                .replace(" ", "_");
    }

    @Named("mapImageUrl")
    default String mapImageUrl(IgdbCover cover) {
        if (cover == null || cover.imageId() == null) {
            return null;
        }

        return "https://images.igdb.com/igdb/image/upload/t_1080p/"
                + cover.imageId()
                + ".jpg";
    }

    @Named("mapToLocalDate")
    static LocalDate mapToLocalDate(Long epoch) {
        return epoch != null
                ? Instant.ofEpochSecond(epoch)
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
                : null;
    }

    @Named("mapFinalGameReleaseDate")
    default LocalDate mapGameReleaseDate(List<IgdbFinalReleaseDate> releaseDates) {
        if (releaseDates == null || releaseDates.isEmpty()) {
            return null;
        }

        return releaseDates.stream()
                .filter(d -> d.getDate() != null)
                .filter(this::isRelevantRelease)
                .map(IgdbFinalReleaseDate::getDate)
                .min(Long::compareTo)
                .map(IgdbMapper::mapToLocalDate)
                .orElse(null);
    }

    default boolean isRelevantRelease(IgdbFinalReleaseDate releaseDate) {
        IgdbReleaseDateStatus status = releaseDate.getStatus();

        if (status == null || status.getName() == null) {
            return true;
        }

        return "Full Release".equals(status.getName());
    }
}