package com.matkon.gamelog.infrastructure.integration.igdb;

import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameDetails;
import com.matkon.gamelog.domain.game.ports.out.GameInfoPort;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbGame;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbGameDetails;
import com.matkon.gamelog.infrastructure.integration.igdb.dto.IgdbTimeToBeat;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class IgdbInfoAdapter implements GameInfoPort {

    private static final int MAX_RESULTS_PER_REQUEST = 500;

    private final RestClient restClient;
    private final IgdbMapper mapper;

    public IgdbInfoAdapter(@Qualifier("igdbRestClient") RestClient restClient, IgdbMapper mapper) {
        this.restClient = restClient;
        this.mapper = mapper;
    }

    @Override
    public List<Game> searchGames(String title) {
        String query = """
                search "%s";
                fields id, name, release_dates.date, release_dates.status.name, release_dates.release_region, cover.image_id;
                where version_parent = null;
                """.formatted(title.replace("\\", "").replace("\"", ""));

        IgdbGame[] response = restClient.post()
                .uri("/games")
                .body(query)
                .retrieve()
                .body(IgdbGame[].class);

        if (response == null) {
            return List.of();
        }

        return Arrays.stream(response)
                .map(mapper::magIgdbGameResponseToGame)
                .toList();
    }

    @Override
    public Game getGame(Long externalId) {
        String query = """
                fields id, name, release_dates.date, release_dates.status.name, release_dates.release_region, cover.image_id;
                where id = %d;
                """.formatted(externalId);

        IgdbGame[] response = restClient.post()
                .uri("/games")
                .body(query)
                .retrieve()
                .body(IgdbGame[].class);

        if (response == null || response.length == 0) {
            return null;
        }

        return mapper.magIgdbGameResponseToGame(response[0]);
    }

    @Override
    public List<Game> getGames(List<Long> externalIds) {
        List<Game> games = new ArrayList<>();
        for (int from = 0; from < externalIds.size(); from += MAX_RESULTS_PER_REQUEST) {
            List<Long> chunk = externalIds.subList(from, Math.min(from + MAX_RESULTS_PER_REQUEST, externalIds.size()));
            String query = """
                    fields id, name, release_dates.date, release_dates.status.name, release_dates.release_region, cover.image_id;
                    where id = (%s);
                    limit %d;
                    """.formatted(chunk.stream().map(String::valueOf).collect(Collectors.joining(",")), chunk.size());

            IgdbGame[] response = restClient.post()
                    .uri("/games")
                    .body(query)
                    .retrieve()
                    .body(IgdbGame[].class);

            if (response != null) {
                Arrays.stream(response)
                        .map(mapper::magIgdbGameResponseToGame)
                        .forEach(games::add);
            }
        }
        return games;
    }

    @Override
    public GameDetails getGameDetails(Long externalId) {
        String query = """
                fields storyline,
                       summary,
                       updated_at,
                       url,
                       screenshots.image_id,
                       artworks.image_id,
                       artworks.artwork_type,
                       videos.name,
                       videos.video_id,
                       genres.name,
                       themes.name,
                       game_modes.name,
                       player_perspectives.name,
                       involved_companies.company.name,
                       involved_companies.developer,
                       involved_companies.publisher,
                       release_dates.date,
                       release_dates.platform.name,
                       release_dates.status.name;
                where id = %d;
                """.formatted(externalId);

        IgdbGameDetails[] response = restClient.post()
                .uri("/games")
                .body(query)
                .retrieve()
                .body(IgdbGameDetails[].class);

        if (response == null || response.length == 0) {
            return null;
        }

        GameDetails details = mapper.mapIgdbGameDetailsDtoToGameDetails(response[0]);
        details.setTimeToBeat(mapper.mapTimeToBeat(getTimeToBeat(externalId)));
        return details;
    }

    private IgdbTimeToBeat getTimeToBeat(Long externalId) {
        IgdbTimeToBeat[] response = restClient.post()
                .uri("/game_time_to_beats")
                .body("fields hastily, normally, completely, count; where game_id = %d;".formatted(externalId))
                .retrieve()
                .body(IgdbTimeToBeat[].class);

        return response == null || response.length == 0 ? null : response[0];
    }
}