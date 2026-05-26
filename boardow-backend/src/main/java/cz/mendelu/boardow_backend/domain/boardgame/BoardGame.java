package cz.mendelu.boardow_backend.domain.boardgame;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "board_games")
@Data
@NoArgsConstructor
public class BoardGame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "board_game_id")
    private Long id;

    @Column(name = "game_type")
    private String gameType;

    @Column(name = "details_description", length = 100000)
    private String detailsDescription;

    @Column(name = "details_image", length = 100000)
    private String detailsImage;

    @Column(name = "details_maxplayers")
    private String detailsMaxPlayers;

    @Column(name = "details_maxplaytime")
    private String detailsMaxPlayTime;

    @Column(name = "details_minage")
    private String detailsMinAge;

    @Column(name = "details_minplayers")
    private String detailsMinPlayers;

    @Column(name = "details_minplaytime")
    private String detailsMinPlayTime;

    @Column(name = "details_name", length = 100000)
    private String detailsName;

    @Column(name = "details_playingtime")
    private String detailsPlayingTime;

    @Column(name = "details_thumbnail", length = 100000)
    private String detailsThumbnail;

    @Column(name = "details_yearpublished")
    private String detailsYearPublished;

    @Column(name = "attributes_boardgameartist", length = 100000)
    private String attributesBoardgameArtist;

    @Column(name = "attributes_boardgamecategory", length = 100000)
    private String attributesBoardgameCategory;

    @Column(name = "attributes_boardgamecompilation", length = 100000)
    private String attributesBoardgameCompilation;

    @Column(name = "attributes_boardgamedesigner", length = 100000)
    private String attributesBoardgameDesigner;

    @Column(name = "attributes_boardgameexpansion", length = 100000)
    private String attributesBoardgameExpansion;

    @Column(name = "attributes_boardgamefamily", length = 100000)
    private String attributesBoardgameFamily;

    @Column(name = "attributes_boardgameimplementation", length = 100000)
    private String attributesBoardgameImplementation;

    @Column(name = "attributes_boardgameintegration", length = 100000)
    private String attributesBoardgameIntegration;

    @Column(name = "attributes_boardgamemechanic", length = 100000)
    private String attributesBoardgameMechanic;

    @Column(name = "attributes_boardgamepublisher", length = 100000)
    private String attributesBoardgamePublisher;

    @Column(name = "attributes_total")
    private String attributesTotal;

    @Column(name = "stats_average")
    private String statsAverage;

    @Column(name = "stats_averageweight")
    private String statsAverageWeight;

    @Column(name = "stats_bayesaverage")
    private String statsBayesAverage;

    @Column(name = "stats_family_abstracts_bayesaverage")
    private String statsFamilyAbstractsBayesAverage;

    @Column(name = "stats_family_abstracts_pos")
    private String statsFamilyAbstractsPos;

    @Column(name = "stats_family_cgs_bayesaverage")
    private String statsFamilyCgsBayesAverage;

    @Column(name = "stats_family_cgs_pos")
    private String statsFamilyCgsPos;

    @Column(name = "stats_family_childrensgames_bayesaverage")
    private String statsFamilyChildrensgamesBayesAverage;

    @Column(name = "stats_family_childrensgames_pos")
    private String statsFamilyChildrensgamesPos;

    @Column(name = "stats_family_familygames_bayesaverage")
    private String statsFamilyFamilygamesBayesAverage;

    @Column(name = "stats_family_familygames_pos")
    private String statsFamilyFamilygamesPos;

    @Column(name = "stats_family_partygames_bayesaverage")
    private String statsFamilyPartygamesBayesAverage;

    @Column(name = "stats_family_partygames_pos")
    private String statsFamilyPartygamesPos;

    @Column(name = "stats_family_strategygames_bayesaverage")
    private String statsFamilyStrategygamesBayesAverage;

    @Column(name = "stats_family_strategygames_pos")
    private String statsFamilyStrategygamesPos;

    @Column(name = "stats_family_thematic_bayesaverage")
    private String statsFamilyThematicBayesAverage;

    @Column(name = "stats_family_thematic_pos")
    private String statsFamilyThematicPos;

    @Column(name = "stats_family_wargames_bayesaverage")
    private String statsFamilyWargamesBayesAverage;

    @Column(name = "stats_family_wargames_pos")
    private String statsFamilyWargamesPos;

    @Column(name = "stats_median")
    private String statsMedian;

    @Column(name = "stats_numcomments")
    private String statsNumComments;

    @Column(name = "stats_numweights")
    private String statsNumWeights;

    @Column(name = "stats_owned")
    private String statsOwned;

    @Column(name = "stats_stddev")
    private String statsStdDev;

    @Column(name = "stats_subtype_boardgame_bayesaverage")
    private String statsSubtypeBoardgameBayesAverage;

    @Column(name = "stats_subtype_boardgame_pos")
    private String statsSubtypeBoardgamePos;

    @Column(name = "stats_trading")
    private String statsTrading;

    @Column(name = "stats_usersrated")
    private String statsUsersRated;

    @Column(name = "stats_wanting")
    private String statsWanting;

    @Column(name = "stats_wishing")
    private String statsWishing;

    @Column(name = "polls_language_dependence", length = 100000)
    private String pollsLanguageDependence;

    @Column(name = "polls_suggested_numplayers_1", length = 100000)
    private String pollsSuggestedNumPlayers1;

    @Column(name = "polls_suggested_numplayers_10", length = 100000)
    private String pollsSuggestedNumPlayers10;

    @Column(name = "polls_suggested_numplayers_2", length = 100000)
    private String pollsSuggestedNumPlayers2;

    @Column(name = "polls_suggested_numplayers_3", length = 100000)
    private String pollsSuggestedNumPlayers3;

    @Column(name = "polls_suggested_numplayers_4", length = 100000)
    private String pollsSuggestedNumPlayers4;

    @Column(name = "polls_suggested_numplayers_5", length = 100000)
    private String pollsSuggestedNumPlayers5;

    @Column(name = "polls_suggested_numplayers_6", length = 100000)
    private String pollsSuggestedNumPlayers6;

    @Column(name = "polls_suggested_numplayers_7", length = 100000)
    private String pollsSuggestedNumPlayers7;

    @Column(name = "polls_suggested_numplayers_8", length = 100000)
    private String pollsSuggestedNumPlayers8;

    @Column(name = "polls_suggested_numplayers_9", length = 100000)
    private String pollsSuggestedNumPlayers9;

    @Column(name = "polls_suggested_numplayers_over", length = 100000)
    private String pollsSuggestedNumPlayersOver;

    @Column(name = "polls_suggested_playerage", length = 100000)
    private String pollsSuggestedPlayerAge;

    @Column(name = "attributes_t_links_concat_2", length = 100000)
    private String attributesTLinksConcat2;

    @Column(name = "stats_family_amiga_bayesaverage")
    private String statsFamilyAmigaBayesAverage;

    @Column(name = "stats_family_amiga_pos")
    private String statsFamilyAmigaPos;

    @Column(name = "stats_family_arcade_bayesaverage")
    private String statsFamilyArcadeBayesAverage;

    @Column(name = "stats_family_arcade_pos")
    private String statsFamilyArcadePos;

    @Column(name = "stats_family_atarist_bayesaverage")
    private String statsFamilyAtaristBayesAverage;

    @Column(name = "stats_family_atarist_pos")
    private String statsFamilyAtaristPos;

    @Column(name = "stats_family_commodore64_bayesaverage")
    private String statsFamilyCommodore64BayesAverage;

    @Column(name = "stats_family_commodore64_pos")
    private String statsFamilyCommodore64Pos;

    @Column(name = "stats_subtype_rpgitem_bayesaverage")
    private String statsSubtypeRpgItemBayesAverage;

    @Column(name = "stats_subtype_rpgitem_pos")
    private String statsSubtypeRpgItemPos;

    @Column(name = "stats_subtype_videogame_bayesaverage")
    private String statsSubtypeVideoGameBayesAverage;

    @Column(name = "stats_subtype_videogame_pos")
    private String statsSubtypeVideoGamePos;

}

