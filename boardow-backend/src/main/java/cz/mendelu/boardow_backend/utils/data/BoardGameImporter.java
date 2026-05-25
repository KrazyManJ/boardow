package cz.mendelu.boardow_backend.utils.data;

import com.opencsv.CSVReader;
import cz.mendelu.boardow_backend.domain.boardgame.BoardGame;
import cz.mendelu.boardow_backend.domain.boardgame.BoardGameService; // Adjust import if needed
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class BoardGameImporter {

    private final BoardGameService boardGameService;
    private final ResourceLoader resourceLoader;

    public BoardGameImporter(BoardGameService boardGameService, ResourceLoader resourceLoader) {
        this.boardGameService = boardGameService;
        this.resourceLoader = resourceLoader;
    }

    @Transactional
    @PostConstruct
    public void importBoardGames() {
        // 1. Check the database FIRST
        if (boardGameService.count() > 0) {
            log.info("Database is already populated. Skipping CSV import.");
            return;
        }

        log.info("Database is empty. Starting CSV import...");

        Resource resource = resourceLoader.getResource("classpath:db/changelog/data.csv");
        List<BoardGame> gamesList = parseBoardGames(resource);

        if (!gamesList.isEmpty()) {
            boardGameService.saveMany(gamesList);
            log.info("Successfully saved {} board games to the database.", gamesList.size());
        }
    }

    public List<BoardGame> parseBoardGames(Resource resource) {
        List<BoardGame> gamesList = new ArrayList<>();

        try (CSVReader reader = new CSVReader(new InputStreamReader(resource.getInputStream()))) {

            reader.skip(1);

            String[] nextLine;
            while ((nextLine = reader.readNext()) != null) {

                BoardGame game = new BoardGame();

                game.setId(parseLongSafe(safeGet(nextLine, 1)));
                game.setGameType(safeGet(nextLine, 2));
                game.setDetailsDescription(safeGet(nextLine, 3));
                game.setDetailsImage(safeGet(nextLine, 4));
                game.setDetailsMaxPlayers(safeGet(nextLine, 5));
                game.setDetailsMaxPlayTime(safeGet(nextLine, 6));
                game.setDetailsMinAge(safeGet(nextLine, 7));
                game.setDetailsMinPlayers(safeGet(nextLine, 8));
                game.setDetailsMinPlayTime(safeGet(nextLine, 9));
                game.setDetailsName(safeGet(nextLine, 10));
                game.setDetailsPlayingTime(safeGet(nextLine, 11));
                game.setDetailsThumbnail(safeGet(nextLine, 12));
                game.setDetailsYearPublished(safeGet(nextLine, 13));
                game.setAttributesBoardgameArtist(safeGet(nextLine, 14));
                game.setAttributesBoardgameCategory(safeGet(nextLine, 15));
                game.setAttributesBoardgameCompilation(safeGet(nextLine, 16));
                game.setAttributesBoardgameDesigner(safeGet(nextLine, 17));
                game.setAttributesBoardgameExpansion(safeGet(nextLine, 18));
                game.setAttributesBoardgameFamily(safeGet(nextLine, 19));
                game.setAttributesBoardgameImplementation(safeGet(nextLine, 20));
                game.setAttributesBoardgameIntegration(safeGet(nextLine, 21));
                game.setAttributesBoardgameMechanic(safeGet(nextLine, 22));
                game.setAttributesBoardgamePublisher(safeGet(nextLine, 23));
                game.setAttributesTotal(safeGet(nextLine, 24));
                game.setStatsAverage(safeGet(nextLine, 25));
                game.setStatsAverageWeight(safeGet(nextLine, 26));
                game.setStatsBayesAverage(safeGet(nextLine, 27));
                game.setStatsFamilyAbstractsBayesAverage(safeGet(nextLine, 28));
                game.setStatsFamilyAbstractsPos(safeGet(nextLine, 29));
                game.setStatsFamilyCgsBayesAverage(safeGet(nextLine, 30));
                game.setStatsFamilyCgsPos(safeGet(nextLine, 31));
                game.setStatsFamilyChildrensgamesBayesAverage(safeGet(nextLine, 32));
                game.setStatsFamilyChildrensgamesPos(safeGet(nextLine, 33));
                game.setStatsFamilyFamilygamesBayesAverage(safeGet(nextLine, 34));
                game.setStatsFamilyFamilygamesPos(safeGet(nextLine, 35));
                game.setStatsFamilyPartygamesBayesAverage(safeGet(nextLine, 36));
                game.setStatsFamilyPartygamesPos(safeGet(nextLine, 37));
                game.setStatsFamilyStrategygamesBayesAverage(safeGet(nextLine, 38));
                game.setStatsFamilyStrategygamesPos(safeGet(nextLine, 39));
                game.setStatsFamilyThematicBayesAverage(safeGet(nextLine, 40));
                game.setStatsFamilyThematicPos(safeGet(nextLine, 41));
                game.setStatsFamilyWargamesBayesAverage(safeGet(nextLine, 42));
                game.setStatsFamilyWargamesPos(safeGet(nextLine, 43));
                game.setStatsMedian(safeGet(nextLine, 44));
                game.setStatsNumComments(safeGet(nextLine, 45));
                game.setStatsNumWeights(safeGet(nextLine, 46));
                game.setStatsOwned(safeGet(nextLine, 47));
                game.setStatsStdDev(safeGet(nextLine, 48));
                game.setStatsSubtypeBoardgameBayesAverage(safeGet(nextLine, 49));
                game.setStatsSubtypeBoardgamePos(safeGet(nextLine, 50));
                game.setStatsTrading(safeGet(nextLine, 51));
                game.setStatsUsersRated(safeGet(nextLine, 52));
                game.setStatsWanting(safeGet(nextLine, 53));
                game.setStatsWishing(safeGet(nextLine, 54));
                game.setPollsLanguageDependence(safeGet(nextLine, 55));
                game.setPollsSuggestedNumPlayers1(safeGet(nextLine, 56));
                game.setPollsSuggestedNumPlayers10(safeGet(nextLine, 57));
                game.setPollsSuggestedNumPlayers2(safeGet(nextLine, 58));
                game.setPollsSuggestedNumPlayers3(safeGet(nextLine, 59));
                game.setPollsSuggestedNumPlayers4(safeGet(nextLine, 60));
                game.setPollsSuggestedNumPlayers5(safeGet(nextLine, 61));
                game.setPollsSuggestedNumPlayers6(safeGet(nextLine, 62));
                game.setPollsSuggestedNumPlayers7(safeGet(nextLine, 63));
                game.setPollsSuggestedNumPlayers8(safeGet(nextLine, 64));
                game.setPollsSuggestedNumPlayers9(safeGet(nextLine, 65));
                game.setPollsSuggestedNumPlayersOver(safeGet(nextLine, 66));
                game.setPollsSuggestedPlayerAge(safeGet(nextLine, 67));
                game.setAttributesTLinksConcat2(safeGet(nextLine, 68));
                game.setStatsFamilyAmigaBayesAverage(safeGet(nextLine, 69));
                game.setStatsFamilyAmigaPos(safeGet(nextLine, 70));
                game.setStatsFamilyArcadeBayesAverage(safeGet(nextLine, 71));
                game.setStatsFamilyArcadePos(safeGet(nextLine, 72));
                game.setStatsFamilyAtaristBayesAverage(safeGet(nextLine, 73));
                game.setStatsFamilyAtaristPos(safeGet(nextLine, 74));
                game.setStatsFamilyCommodore64BayesAverage(safeGet(nextLine, 75));
                game.setStatsFamilyCommodore64Pos(safeGet(nextLine, 76));
                game.setStatsSubtypeRpgItemBayesAverage(safeGet(nextLine, 77));
                game.setStatsSubtypeRpgItemPos(safeGet(nextLine, 78));
                game.setStatsSubtypeVideoGameBayesAverage(safeGet(nextLine, 79));
                game.setStatsSubtypeVideoGamePos(safeGet(nextLine, 80));

                // Only add if it has a valid ID
                if (game.getId() != null) {
                    gamesList.add(game);
                }
            }
            log.info("Parsed {} board games from CSV.", gamesList.size());

        } catch (Exception e) {
            log.error("Error parsing board games CSV file", e);
        }
        return gamesList;
    }

    private String safeGet(String[] row, int index) {
        if (index < row.length) {
            String value = row[index].trim();
            return value.isEmpty() ? null : value;
        }
        return null;
    }

    private Long parseLongSafe(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            log.warn("Could not parse number from string: {}", value);
            return null;
        }
    }
}