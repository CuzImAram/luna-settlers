package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javafx.collections.ListChangeListener;
import javafx.scene.image.Image;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class ActiveGameService {

    private static final AppLogger log = AppLogger.of(ActiveGameService.class);
    // _______ Injects _____________
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    PioneersService pioneersService;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    Subscriber subscriber;
    // _______ Fields ______________
    EventDispatcher eventDispatcher = new EventDispatcher();
    String currentUserId = null;
    boolean gameInFoundingPhase = true;
    List<String> finishedFoundingSteps = new ArrayList<>();
    private List<ResourceDetail> outpostResources;
    private List<ResourceDetail> hyperlaneResources;
    private List<ResourceDetail> starbaseResources;
    // _______ ObservableLists _____

    /**
     * Constructor for ActiveGameService.
     * Injected by Dagger.
     */
    @Inject
    public ActiveGameService() {
    }

    /**
     * Initializes the ActiveGameService.
     * Sets up listeners for game moves and expected moves.
     * Initializes resource records.
     */
    public void init() {
        log.info("AGS", "Initializing ActiveGameService");
        currentUserId = tokenProvider.getCurrentUser()._id();
        activeGameCache.getMove().addListener((observable, oldValue, newValue) -> {
            expectedMove(newValue);
        });
        activeGameCache.getExpectedMove().addListener((ListChangeListener<ExpectedMove>) c -> {
            log.info("AGS", "Found expected moves in active game");
            if (!activeGameCache.getExpectedMove().isEmpty()) {
                ExpectedMove first = activeGameCache.getExpectedMove().getFirst();
                handleExpectedMoves(first);
                log.info("AGS", "Expected move changed: {}", first);
            }
        });
        activeGameCache.getMove().addListener((observable, oldValue, newValue) -> {
            System.out.println(newValue);
        });
        initializeRessourceRecord();
    }

    // Handles expected moves based on the current game state and player.
    private void handleExpectedMoves(ExpectedMove expectedMove) {
        if (!expectedMove.players().contains(currentUserId)) {
            EventUtil event = new EventUtil(
                    "not-my-turn"
            );
            eventDispatcher.emit(event.getEvent());
        } else {
            log.info("AGS", "Handling expected move: {}", expectedMove);
            String actionType = expectedMove.action();
            switch (actionType) {
                case "founding-roll" -> {
                    log.info("AGS", "Founding roll expected, rolling dice...");
                    handleNextFoundingEvent(expectedMove, "founding-roll");
                }
                case "founding-settlement-1" -> {
                    log.info("AGS", "Founding settlement step 1 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-settlement-1");
                }
                case "founding-settlement-2" -> {
                    log.info("AGS", "Founding settlement step 2 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-settlement-2");
                }
                case "founding-road-1" -> {
                    log.info("AGS", "Founding road step 1 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-road-1");
                }
                case "founding-road-2" -> {
                    log.info("AGS", "Founding road step 2 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-road-2");
                }
                case "roll" -> {
                    log.info("AGS", "Rolling dice expected, rolling...");
                    handleNextEvent("build");
                }
                case "build" -> {
                    log.info("AGS", "Building expected, creating building...");
                    handleNextEvent("build");
                }
            }
        }

    }

    // Emits an event for the next game action.
    private void handleNextEvent(String action) {
        EventUtil event = new EventUtil(
            action,
            Map.of(
                "gameId", activeGameCache.getGameId(),
                "userId", currentUserId
            )
        );
        this.eventDispatcher.emit(event.getEvent());
    }

    // Emits an event for the next founding phase action.
    private void handleNextFoundingEvent(ExpectedMove expectedMove, String actionEvt) {
        EventUtil event = new EventUtil(
            actionEvt,
            Map.of(
                "expectedMove", expectedMove
            )
        );
        this.eventDispatcher.emit(event.getEvent());
    }

    /**
     * Registers a listener object with the event dispatcher.
     * @param listener The listener object to register.
     */
    public void addDispatcher(Object listener) {
        eventDispatcher.register(listener);
    }

    /**
     * Sends a move to the server to create a building.
     * @param action The action type for the move.
     * @param building The DTO containing building information.
     */
    public void createBuilding(String action, CreateBuildingDto building) {
        log.info("AGS", "Creating building with action: {}, building: {}", action, building);
        this.pioneersService.move(
            this.activeGameCache.getGameId(),
            action,
            building
        ).blockingSubscribe(
            move -> {
                log.info("AGS", "Building created successfully");
            },
            throwable -> {
                log.error("AGS", "Error creating building: {}", throwable);
            }
        );
    }

    // Emits an event when a move is expected.
    private void expectedMove(Move move) {
        EventUtil eventUtil = new EventUtil(
            "init",
            Map.of(
                "gameId", activeGameCache.getGameId(),
                "move", move,
                "userId", currentUserId
            )
        );
        eventDispatcher.emit(eventUtil.getEvent());
    }

    /**
     * Sends a move to the server to roll the dice during the founding phase.
     */
    public void rollDiceForFounding() {
        subscriber.subscribe(
            this.pioneersService.move(
                this.activeGameCache.getGameId(),
                "founding-roll",
                null
            ).subscribe(
                move -> {
                    log.info("AGS", "Founding roll successful: {}", move);
                },
                throwable -> {
                    log.error("AGS", "Error during founding roll: {}", throwable);
                }
            )
        );
    }

    // _______ Functions _____________

    /**
     * Sends a move to the server to create a building at the specified coordinates and side.
     * @param x The x-coordinate.
     * @param y The y-coordinate.
     * @param z The z-coordinate.
     * @param side The side of the hex.
     * @param buildingType The type of building to create.
     */
    public void createBuilding(
        int x,
        int y,
        int z,
        int side,
        BuildingEnum buildingType
    ) {
        subscriber.subscribe(
            this.pioneersService.move(
                    this.activeGameCache.getGameId(),
                    "build",
                    new CreateBuildingDto(x, y, z, side, buildingType
                    )
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    move -> {
                        log.info("AGS", "Building created successfully: {}", move);
                    },
                    throwable -> {
                        log.error("AGS", "Error creating building: {}", throwable);
                    }
                )
        );
    }

    /**
     * Sends a move to the server to roll the dice.
     */
    public void rollDice() {
        subscriber.subscribe(
            this.pioneersService.move(
                this.activeGameCache.getGameId(),
                "roll",
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Dice rolled successfully: {}", move);
                },
                throwable -> {
                    log.error("AGS", "Error rolling dice: {}", throwable);
                }
            )
        );
    }

    /**
     * Sends a move to the server to finish the current player's turn.
     */
    public void finishTurn() {
        subscriber.subscribe(
            this.pioneersService.move(
                this.activeGameCache.getGameId(),
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Turn finished successfully: {}", move);
                },
                throwable -> {
                    log.error("AGS", "Error finishing turn: {}", throwable);
                }
            )
        );
    }

    // _____ Resource Record Initialization ___________

    //TODO: ADD SERVER RESOURCE COUNT

    // Initializes the records for resources needed for different structures.
    private void initializeRessourceRecord() {
        String basePath = "/de/uniks/stp25/settletp/assets/hud/";
        Image foodImage = new Image(getClass().getResource(basePath + "resource-food.png").toExternalForm());
        Image bioFiberImage = new Image(getClass().getResource(basePath + "resource-biofiber.png").toExternalForm());
        Image carbonFiberImage = new Image(getClass().getResource(basePath + "resource-carbonfiber.png").toExternalForm());
        Image alloysImage = new Image(getClass().getResource(basePath + "resource-alloys.png").toExternalForm());
        Image heliumImage = new Image(getClass().getResource(basePath + "resource-helium.png").toExternalForm());

        // --- Outpost Tooltip Data ---
        outpostResources = Arrays.asList(
            new ResourceDetail("1", foodImage),
            new ResourceDetail("1", bioFiberImage),
            new ResourceDetail("1", carbonFiberImage),
            new ResourceDetail("1", alloysImage)
        );

        // --- Hyperlane Tooltip Data ---
        hyperlaneResources = Arrays.asList(
            new ResourceDetail("1", carbonFiberImage),
            new ResourceDetail("1", alloysImage)
        );

        // --- Starbase Tooltip Data ---
        starbaseResources = Arrays.asList(
            new ResourceDetail("2", foodImage),
            new ResourceDetail("3", heliumImage)
        );
    }

    /**
     * Gets the list of resources required for an outpost.
     * @return A list of ResourceDetail objects for outposts.
     */
    public List<ResourceDetail> getOutpostResources() {
        return outpostResources;
    }

    /**
     * Gets the list of resources required for a hyperlane.
     * @return A list of ResourceDetail objects for hyperlanes.
     */
    public List<ResourceDetail> getHyperlaneResources() {
        return hyperlaneResources;
    }

    /**
     * Gets the list of resources required for a starbase.
     * @return A list of ResourceDetail objects for starbases.
     */
    public List<ResourceDetail> getStarbaseResources() {
        return starbaseResources;
    }
}