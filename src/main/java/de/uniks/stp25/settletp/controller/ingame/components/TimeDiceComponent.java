package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.jetbrains.annotations.NotNull;

@Component(view = "TimeDiceComponent.fxml")
public class TimeDiceComponent extends VBox {

    private static final AppLogger log = AppLogger.of(TimeDiceComponent.class);

    @FXML
    public ImageView nixie0;
    @FXML
    public ImageView nixie1;
    @FXML
    public ImageView nixie2;
    @FXML
    public ImageView nixie3;
    @FXML
    public HBox clockDice;
    @FXML
    public Line underLine;

    @Inject
    ActiveGameService activeGameService;
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    public EventDispatcher eventDispatcher;

    @Param("parentPane")
    public StackPane parentPane;
    @Param("parentBoxOffer")
    public HBox parentBox;

    private final Random random = new Random();
    // track which nixies have been stopped
    private final boolean[] stopped = new boolean[4];
    private static final String IMAGE_PATH_FORMAT = "/de/uniks/stp25/settletp/assets/overlay/nixie-%d.png";

    // timing constants
    private static final Duration INITIAL_SHUFFLE_INTERVAL = Duration.millis(
        1); // Start interval
    private static final Duration SHUFFLE_LOOP_INTERVAL = Duration.millis(
        10); // Shuffle loop
    private static final Duration MAX_SHUFFLE_INTERVAL = Duration.millis(
        100); // Maximum interval
    private static final Duration COUNTDOWN_STEP_INTERVAL = MAX_SHUFFLE_INTERVAL;
    // Constant for nixie countdown step interval
    private static final Duration DURATION_ANIMATION = Duration.seconds(
        0.2); // Total animation duration
    private static final Duration DICE_STOP = Duration.seconds(
        0.2); // Interval between each nixie stopping
    private static final Duration DICE_ANIMATION_COMPLETE = DURATION_ANIMATION.add(
        DICE_STOP.multiply(4)); // Complete animation duration
    private static final Duration DICE_RESULT_VIEW_DURATION = Duration.seconds(1.5)
        .add(DICE_ANIMATION_COMPLETE);
    private static final Duration TIME_TURN = Duration.seconds(
        90); // Total turn time in sec
    private static final Duration COMPLETE_TIME = TIME_TURN.add(DICE_RESULT_VIEW_DURATION);

    // Countdown timer constants and variables
    private Duration currentTime;
    private Timeline countdownTimeline;
    private Timeline offerCountdownTimeline;
    private boolean isCountdownRunning = false;
    private boolean diceAnimationCompleted = false;

    // Store last dice values for hover exit
    private int lastDiceVal0, lastDiceVal1, lastDiceVal2, lastDiceVal3;
    private boolean isHoveringClockDice = false; // flag for hover state

    // Fields for dynamic shuffle interval
    private boolean isShufflingActive = false;
    private long animationStartTimeNanos;
    // New fields for per-nixie shuffle logic
    private long[] nixieLastShuffleTimeNanos;
    private Duration[] nixieStopTimesFromAnimationStart;

    // PauseTransition for displaying dice results after animation
    private PauseTransition diceResultDisplayPause;
    private boolean isInDiceResultPause = false;

    private int finalSum = 0; // The final sum of the dice roll, used in the stopping sequence
    private static boolean clickedButton = false; // Flag to track if the button was clicked
    private boolean isFirstRoll = true; // Flag to track if this is the first roll of the game

    // PauseTransition for delaying countdown startA1
    private PauseTransition preCountdownPause;

    /**
     * Constructor for the TimeDiceComponent. This constructor is used by the Dagger dependency
     * injection framework.
     */
    @Inject
    public TimeDiceComponent() {
    }

    /**
     * Initializes the component by registering it with the ActiveGameService dispatcher.
     */
    @OnInit
    public void init() {
        activeGameService.addDispatcher(this);
    }

    /**
     * Resets the component's state when it is rendered. This includes resetting flags for the
     * countdown, dice animation, shuffling, hover state, and more.
     */
    @OnRender
    public void onRender() {
        isCountdownRunning = false; // Reset countdown state on render
        diceAnimationCompleted = false; // Reset dice animation state on render
        isShufflingActive = false; // Reset shuffling state on render
        isHoveringClockDice = false;
        isInDiceResultPause = false; // Reset dice result pause state on render
        clickedButton = false; // Reset clicked button state on render
        isFirstRoll = true; // Reset first roll state on render
        log.info("TimeDiceComponent", "Component rendered. Resetting states.");
    }

    // ______ Event and Turn handler ________

    /**
     * Handles the event when it is not the current player's turn. Disables the clock dice and
     * starts the appropriate animation or countdown based on the game state action.
     */
    @OnEvent("not-my-turn")
    public void handleNotMyTurn() {
        clockDice.setDisable(true); // Ensure dice is disabled
        log.info("TimeDiceComponent", "Not my turn, disabling clock dice.");
        String action = activeGameService.getGameStateLabel().get("action");
        if (action == null) {
            log.warn("TimeDiceComponent",
                "Action is null in handleNotMyTurn. Dice remains disabled.");
            return;
        }
        switch (action) {
            case "roll":
                log.info("TimeDiceComponent",
                    "Other player is rolling. Starting animation display.");
                startAnimation(); // Display the animation
                break;
            case "build":
                log.info("TimeDiceComponent",
                    "Other player is building. Starting countdown display.");
                initializeTimerAndStartCountdown(false); // It's not this client's turn to build
                break;
            default:
                log.warn("TimeDiceComponent",
                    "Unknown action in handleNotMyTurn: " + action + ". Dice remains disabled.");
                break;
        }
    }

    @OnEvent("drop")
    public void handleDrop() {
        log.info("TimeDiceComponent", "Drop event received. Resetting states.");
        clockDice.setDisable(true);
    }

    @OnEvent("discard")
    public void handleDiscard() {
        log.info("TimeDiceComponent", "Discard event received. Resetting states.");
        clockDice.setDisable(false);
    }

    @OnEvent("build-road")
    public void handleBuildRoad() {
        log.info("TimeDiceComponent", "Build road event received. Resetting states.");
        clockDice.setDisable(true);
    }

    @OnEvent("rob")
    public void handleRob() {
        log.info("TimeDiceComponent", "Rob event received. Resetting states.");
        clockDice.setDisable(true);
    }

    /**
     * Handles the event when a roll is triggered in the game. Starts the dice animation sequence.
     */
    @OnEvent("roll")
    public void handleRoll() {
        log.info("TimeDiceComponent", "Roll event received.");
        startAnimation();
        if (isFirstRoll) {
            isFirstRoll = false;
            // Show first-roll tooltip for 5 seconds
            Tooltip tooltip = new Tooltip("Click the clock to end your turn");
            tooltip.getStyleClass().add("tooltip-resources");
            // Position tooltip directly under the center of the clockDice HBox
            Point2D p = clockDice.localToScreen(clockDice.getWidth() / 2, clockDice.getHeight());
            tooltip.show(clockDice, p.getX(), p.getY());
            // Center tooltip horizontally under the HBox
            var window = tooltip.getScene().getWindow();
            window.setX(p.getX() - window.getWidth() / 2);
            PauseTransition pause = new PauseTransition(Duration.seconds(5));
            pause.setOnFinished(event -> {
                if (tooltip.isShowing()) {
                    tooltip.hide();
                }
            });
            pause.play();
        }
    }

    /**
     * Handles the event when a die trigger is received with parameters (e.g., dice roll value).
     * Updates the finalSum used for the dice animation.
     *
     * @param params Map containing the dice roll value (key: "rollValue").
     */
    @OnEvent("dice-trigger")
    public void handleDiceTrigger(Map<String, Object> params) {
        log.info("TimeDiceComponent", "Dice trigger event received with rollVal: {} ",
            params.get("rollValue"));
        finalSum = (int) params.get("rollValue");
        log.info("TimeDiceComponent", "Final sum set to: {}", finalSum);
    }

    /**
     * Handles the event when a build phase is triggered in the game. Initializes and starts the
     * countdown timer for the build phase.
     */
    @OnEvent("build")
    public void handleBuild() {
        log.info("TimeDiceComponent", "Build event received.");
        initializeTimerAndStartCountdown(true); // It is this client's turn to build
    }

    /**
     * Starts the countdown for a trade offer. It displays the time remaining until the offer is
     * automatically declined and resumes the main turn timer when finished.
     */
    private void startOfferCountdown() {
        log.info("TimeDiceComponent", "Countdown Offer started");
        clockDice.setDisable(true);
        Duration offerDuration = TradeOfferFromOriginComponent.getAutoDeclineDelay();
        final Duration[] currentOfferTime = {offerDuration};

        updateNixieTimeDisplay(currentOfferTime[0]);

        offerCountdownTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            currentOfferTime[0] = currentOfferTime[0].subtract(Duration.seconds(1));
            updateNixieTimeDisplay(currentOfferTime[0]);
        }));
        offerCountdownTimeline.setCycleCount((int) offerDuration.toSeconds());
        offerCountdownTimeline.setOnFinished(event -> {
            if (countdownTimeline != null) {
                updateNixieTimeDisplay(currentTime);
                log.info("TimeDiceComponent", "Countdown Offer finished");
            }
        });
        offerCountdownTimeline.play();
    }

    /**
     * Called when the component is rendered by the FulibFX framework. This method adds the
     * component to its parent, initializes the underline visibility, sets up mouse event handlers
     * for the clock dice, and starts the initial countdown.
     */
    @OnRender
    public void render() {
        if (parentPane != null) {
            parentPane.getChildren().add(this);
        }

        // only for HBox offer
        if (parentBox != null) {
            parentBox.getChildren().add(this);
            startOfferCountdown();
        }

        underLine.setVisible(false); // Ensure line is initially invisible
        clockDice.setDisable(true);

        clockDice.setOnMouseEntered(event -> {
            isHoveringClockDice = true; // Set hover flag

            if (isCountdownRunning) { // Only show hover effect if timer is running
                if (underLine != null) {
                    underLine.setVisible(true);
                }
                // Set nixies to 0 only if timer is running and dice are not actively shuffling
                if (!isShufflingActive) { // Changed from shuffleTimeline check
                    updateNixieTimeDisplay(Duration.ZERO);
                }
            }
        });

        clockDice.setOnMouseExited(event -> {
            isHoveringClockDice = false; // Clear hover flag
            // Directly ensure underline is hidden on mouse exit, regardless of other states.
            if (underLine != null) {
                underLine.setVisible(false);
            }

            // Restore nixie display based on the component's actual current state
            if (!isShufflingActive) { // Changed from shuffleTimeline check
                if (isCountdownRunning) {
                    updateNixieTimeDisplay(currentTime);
                } else if (diceAnimationCompleted) {
                    loadNixie(0, lastDiceVal0);
                    loadNixie(1, lastDiceVal1);
                    loadNixie(2, lastDiceVal2);
                    loadNixie(3, lastDiceVal3);
                } else {
                    // Default case: Timer not running, dice not completed (e.g., timer expired)
                    updateNixieTimeDisplay(currentTime != null ? currentTime : Duration.ZERO);
                }
            }
        });

        clockDice.setOnMouseClicked(actionEvent -> {
            clickedButton = true;
            // Enhanced logging for better state understanding on click
            String shuffleStatus =
                isShufflingActive ? "ACTIVE" : "INACTIVE"; // Updated logging for shuffle status
            log.info("TimeDiceComponent: Clock dice clicked",
                "Current State: isCountdownRunning=" + isCountdownRunning +
                    ", diceAnimationCompleted=" + diceAnimationCompleted +
                    ", shuffleTimelineStatus=" + shuffleStatus);

            // Deactivate hover effect immediately when countdown is stopped by a click
            isHoveringClockDice = false;
            if (underLine != null) {
                underLine.setVisible(false);
            }
            if (isCountdownRunning) {
                log.info("TimeDiceComponent: Countdown",
                    "Player clicked clock. Stopping countdown and finishing turn.");
                stopCountdownLogic();
                activeGameService.finishTurn();
            } else {
                // Click ignored: only actionable during countdown
                log.warn("TimeDiceComponent: Clock dice click ignored.", "Not in countdown state.");
            }
        });
    }

    /**
     * Initializes the countdown timer to the full turn duration (TIME_TURN) and then starts the
     * countdown logic.
     *
     * @param isMyBuildTurn true if it is the current player's turn to build, false otherwise.
     */
    private void initializeTimerAndStartCountdown(boolean isMyBuildTurn) {
        log.info("TimeDiceComponent: Timer",
            "Initializing and starting countdown from " + TIME_TURN + ". Is my build turn: "
                + isMyBuildTurn);
        currentTime = TIME_TURN;
        startOrRestartCountdownLogic(isMyBuildTurn);
    }

    /**
     * Manages the core countdown mechanism. If a countdown timeline already exists, it is stopped.
     * Ensures currentTime is valid (resets to TIME_TURN if not). Creates a new Timeline that
     * triggers every second: - Decrements currentTime. - Updates the nixie display. - If
     * currentTime reaches zero, stops the countdown and starts the dice animation. Sets the
     * timeline to run indefinitely and starts it. Updates countdown state flags.
     *
     * @param isMyBuildTurn true if it is the current player's turn to build, false otherwise.
     */
    private void startOrRestartCountdownLogic(boolean isMyBuildTurn) {
        if (preCountdownPause != null) {
            preCountdownPause.stop();
        }
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }

        clockDice.setDisable(true); // Ensure dice is locked during DICE_RESULT_VIEW_DURATION
        log.info("TimeDiceComponent", "Dice locked for DICE_RESULT_VIEW_DURATION.");

        PauseTransition checkNixiePause = new PauseTransition(DICE_ANIMATION_COMPLETE);
        checkNixiePause.setOnFinished(evt -> {
            checkNixieResult();
            log.info("TimeDiceComponent", "CheckNixiePause finished. Dice animation completed.");
        });
        checkNixiePause.play();

        preCountdownPause = new PauseTransition(DICE_RESULT_VIEW_DURATION);
        preCountdownPause.setOnFinished(evt -> {
            if (currentTime == null || currentTime.toMillis() <= 0) {
                log.info("TimeDiceComponent", "Resetting countdown to TIME_TURN");
                currentTime = TIME_TURN;
            }
            updateNixieTimeDisplay(currentTime); // Show timer value
            countdownTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                currentTime = currentTime.subtract(Duration.seconds(1));
                updateNixieTimeDisplay(currentTime);
                if (currentTime.toMillis() <= 0) {
                    stopCountdownLogic();
                    log.info("TimeDiceComponent", "Time's up! Finishing turn.");
                    activeGameService.finishTurn();
                    updateNixieTimeDisplay(Duration.ZERO); // Show 00:00 when time is up
                    clockDice.setDisable(true); // Lock dice when turn ends
                }
            }));
            countdownTimeline.setCycleCount(Timeline.INDEFINITE);
            countdownTimeline.play();
            log.info("TimeDiceComponent", "Countdown timer started.");

            isCountdownRunning = true; // Ensure this flag is set when countdown starts
            diceAnimationCompleted = false; // Once timer starts, the "dice completed" phase for hover is over

            if (isMyBuildTurn) {
                clockDice.setDisable(false); // Unlock dice for the player whose build turn it is
                log.info("TimeDiceComponent", "Dice unlocked for current player's build phase.");
            } else {
                clockDice.setDisable(true); // Ensure dice remains locked for not-my-turn player
                clickedButton = true;
                log.info("TimeDiceComponent",
                    "Dice remains locked (not my build phase) and Clicked Button true.");
            }
        });
        preCountdownPause.play();
    }

    /**
     * Stops the currently active countdown timeline, if one exists. Sets the isCountdownRunning
     * flag to false.
     */
    private void stopCountdownLogic() {
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }
        isCountdownRunning = false;
        log.info("TimeDiceComponent: Timer", "Countdown stopped. isCountdownRunning=false");
    }

    /**
     * Updates the nixie tube display to show the provided time duration. The display is not updated
     * if the mouse is currently hovering over the clock dice and the countdown is running (to keep
     * the "0000" hover effect).
     *
     * @param duration The time duration to display. If negative, 00:00 is shown.
     */
    private void updateNixieTimeDisplay(Duration duration) {
        // If hovering while countdown is running, don't update display with time
        if (isHoveringClockDice && isCountdownRunning && !duration.equals(Duration.ZERO)) {
            return;
        }

        long totalSeconds = (long) duration.toSeconds();
        if (totalSeconds < 0) {
            totalSeconds = 0; // Display 00:00 if time is negative
        }

        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;

        loadNixie(0, (int) (minutes / 10)); // Tens of minutes
        loadNixie(1, (int) (minutes % 10)); // Units of minutes
        loadNixie(2, (int) (seconds / 10)); // Tens of seconds
        loadNixie(3, (int) (seconds % 10)); // Units of seconds
    }


    /**
     * Starts the dice shuffling animation sequence. If an animation is already active
     * (isShufflingActive is true), this method returns early. Resets the 'stopped' state for all
     * nixies and marks diceAnimationCompleted as false. Hides the underline and resets the hover
     * flag. Records the animation start time using System.nanoTime(). Sets isShufflingActive to
     * true and initiates the first step of the shuffle animation by calling performShuffleStep().
     * Finally, creates and plays a PauseTransition (via getPauseTransition) which will trigger the
     * nixie stopping sequence after DURATION_ANIMATION.
     */
    private void startAnimation() {
        log.info("TimeDiceComponent: Dice Animation", "StartAnimation requested");
        startEvent();
        Arrays.fill(stopped, false);
        log.info("TimeDiceComponent: Dice Animation", "Starting.");
        clockDice.setDisable(true); // Disable button during animation AND dice result view

        this.animationStartTimeNanos = System.nanoTime(); // Record animation start time

        // Initialize per-nixie shuffle state
        nixieLastShuffleTimeNanos = new long[4];
        Arrays.fill(nixieLastShuffleTimeNanos, this.animationStartTimeNanos);
        nixieStopTimesFromAnimationStart = new Duration[4];
        for (int i = 0; i < 4; i++) {
            nixieStopTimesFromAnimationStart[i] = DURATION_ANIMATION.add(DICE_STOP.multiply(i));
        }

        performShuffleStep(); // Start the new shuffle loop

        PauseTransition pause = getPauseTransition();
        pause.play();
    }

    private void startEvent() {
        PauseTransition pause = new PauseTransition(COMPLETE_TIME);
        pause.setOnFinished(evt -> {
            log.info("TimeDiceComponent", "Event Pause finished. Starting event time-up.");
            EventUtil eventUtil = new EventUtil("time-up");
            eventDispatcher.emit(eventUtil.getEvent());
        });
        PauseTransition pause2 = new PauseTransition(DICE_ANIMATION_COMPLETE);
        pause2.setOnFinished(evt -> {
            log.info("TimeDiceComponent",
                "Dice Animation completely  finished. Starting event dice-animation-complete.");
            EventUtil eventUtil = new EventUtil("dice-animation-complete");
            eventDispatcher.emit(eventUtil.getEvent());
        });
    }

    /**
     * Creates and configures a PauseTransition that lasts for DURATION_ANIMATION. When this pause
     * finishes, it triggers the sequence to stop the nixie tubes one by one. A random sum (2-12) is
     * generated for the last two nixies. A new Timeline is created to schedule the stopping of each
     * nixie tube using addNixieStopToTimeline, with each stop delayed by DICE_STOP relative to the
     * previous one.
     *
     * @return A configured PauseTransition, ready to be played.
     */
    @NotNull
    private PauseTransition getPauseTransition() {
        PauseTransition pause = new PauseTransition(DURATION_ANIMATION);
        pause.setOnFinished(e -> {
            //final int finalSum = activeGameCache.getLastRollProperty().get();
            log.info("TimeDiceComponent: Dice Animation",
                "Initial pause finished, starting nixie stop sequence");
            int targetNixie2 = finalSum / 10;
            int targetNixie3 = finalSum % 10;

            Timeline stopTimeline = new Timeline();

            // Nixie 0 stops first, target is 0
            addNixieStopToTimeline(stopTimeline, 0, 0, 0, false);
            // Nixie 1 stops second, target is 0
            addNixieStopToTimeline(stopTimeline, 1, 0, 1, false);
            // Nixie 2 stops third, target is finalSum / 10
            int stopMultiplierNixie2 = 2;
            addNixieStopToTimeline(stopTimeline, 2, targetNixie2, stopMultiplierNixie2, false);

            // Calculate stopMultiplier for Nixie 3 to ensure Nixie 2 finishes before Nixie 3.
            // The time for a nixie i to finish its countdown, relative to the start of the stopTimeline, is:
            // FinishTime_i = (stopMultiplier_i * DS) + ((9 - target_i) * CSI)
            // We need FinishTime_Nixie2 <= FinishTime_Nixie3.
            // (stopMultiplierNixie2 * DS) + ((9 - targetNixie2) * CSI) <=
            // (newStopMultiplierNixie3 * DS) + ((9 - targetNixie3) * CSI)
            // Let newStopMultiplierNixie3 = stopMultiplierNixie2 + effectiveMultiplierN2N3.
            // So, the delay between start of N2's countdown and start of N3's countdown is effectiveMultiplierN2N3 * DS.
            // (stopMultiplierNixie2 * DS) + ((9 - targetNixie2) * CSI) <=
            // ( (stopMultiplierNixie2 + effectiveMultiplierN2N3) * DS) + ((9 - targetNixie3) * CSI)
            // ((9 - targetNixie2) * CSI) <= (effectiveMultiplierN2N3 * DS) + ((9 - targetNixie3) * CSI)
            // ((targetNixie3 - targetNixie2) * CSI) <= effectiveMultiplierN2N3 * DS
            // effectiveMultiplierN2N3 >= (targetNixie3 - targetNixie2) * CSI / DS

            double csiMillis = COUNTDOWN_STEP_INTERVAL.toMillis();
            double dsMillis = DICE_STOP.toMillis();

            double minEffectiveMultiplier =
                ((double) targetNixie3 - targetNixie2) * csiMillis / dsMillis;

            // The effective multiplier determines how many DICE_STOP intervals after Nixie 2 starts its countdown,
            // Nixie 3 will start its countdown. It must be at least 1.
            int effectiveDiceStopMultiplierN2N3 = Math.max(1,
                (int) Math.ceil(minEffectiveMultiplier));

            int stopMultiplierNixie3 = stopMultiplierNixie2 + effectiveDiceStopMultiplierN2N3;

            addNixieStopToTimeline(stopTimeline, 3, targetNixie3, stopMultiplierNixie3,
                true); // Last stop
            stopTimeline.play();
        });
        return pause;
    }

    /**
     * Performs a single step in the dice shuffling animation. If the animation is not active
     * (isShufflingActive is false), this method returns early. Calculates the elapsed time since
     * the animation started. Calls shuffleAllDigits() to update the nixie tube displays. Calculates
     * the delay for the next shuffle step using exponential interpolation: - The interval starts at
     * INITIAL_SHUFFLE_INTERVAL. - It increases linearly towards MAX_SHUFFLE_INTERVAL over
     * DURATION_ANIMATION. - Progress is clamped between 0.0 and 1.0. - The calculated interval is
     * ensured to be at least 1ms. If the animation is still active, schedules the next call to
     * performShuffleStep after the calculated delay using a new Timeline.
     */
    private void performShuffleStep() {
        if (!isShufflingActive) {
            return; // Stop shuffling if not active
        }

        long nowNanos = System.nanoTime();
        double elapsedTimeOverallMillis = (nowNanos - this.animationStartTimeNanos) / 1_000_000.0;

        for (int nixieIndex = 0; nixieIndex < 4; nixieIndex++) {
            if (!stopped[nixieIndex]) {
                double actualStopTimeForNixieMillis = nixieStopTimesFromAnimationStart[nixieIndex].toMillis();

                double progressToStop = 0.0;
                if (actualStopTimeForNixieMillis > 0) { // Avoid division by zero if stop time is 0
                    progressToStop = elapsedTimeOverallMillis / actualStopTimeForNixieMillis;
                }
                progressToStop = Math.max(0.0, Math.min(1.0, progressToStop)); // Clamp progress

                double minIntervalMillis = INITIAL_SHUFFLE_INTERVAL.toMillis();
                double maxIntervalMillis = MAX_SHUFFLE_INTERVAL.toMillis();

                // Interval calculation: starts fast (minInterval), ends slow (maxInterval)
                // Formula: MIN * (MAX/MIN)^progress
                double currentRequiredIntervalMillis =
                    minIntervalMillis * Math.pow(maxIntervalMillis / minIntervalMillis,
                        progressToStop);
                currentRequiredIntervalMillis = Math.max(1.0,
                    currentRequiredIntervalMillis); // Ensure positive delay

                long timeSinceLastShuffleNanos = nowNanos - nixieLastShuffleTimeNanos[nixieIndex];
                double timeSinceLastShuffleMillis = timeSinceLastShuffleNanos / 1_000_000.0;

                if (timeSinceLastShuffleMillis >= currentRequiredIntervalMillis) {
                    loadNixie(nixieIndex, random.nextInt(10));
                    nixieLastShuffleTimeNanos[nixieIndex] = nowNanos;
                }
            }
        }

        // Schedule the next shuffle step if still active.
        if (isShufflingActive) {
            Timeline nextStepTimeline = new Timeline(
                new KeyFrame(SHUFFLE_LOOP_INTERVAL, e -> performShuffleStep()));
            nextStepTimeline.play();
        }
    }

    /**
     * Helper method to store the last dice value for a given nixie position.
     *
     * @param nixiePos The position of the nixie (0-3).
     * @param nixieNum The final number displayed on the nixie.
     */
    private void storeLastDiceValue(int nixiePos, int nixieNum) {
        switch (nixiePos) {
            case 0:
                lastDiceVal0 = nixieNum;
                break;
            case 1:
                lastDiceVal1 = nixieNum;
                break;
            case 2:
                lastDiceVal2 = nixieNum;
                break;
            case 3:
                lastDiceVal3 = nixieNum;
                break;
        }
    }

    /**
     * Helper method to complete the overall dice animation. Stops the shuffling loop and marks the
     * animation as completed.
     */
    private void completeOverallAnimation() {

        isShufflingActive = false; // Stop the shuffling loop
        diceAnimationCompleted = true; // Dice values are set and stable
        checkNixieResult();
        log.info("TimeDiceComponent", "Overall dice animation completed. Stopping shuffling.");

        //clockDice.setDisable(true); // Keep button disabled during the pause

        log.info("TimeDiceComponent",
            "Dice Animation Complete. Starting " + DICE_RESULT_VIEW_DURATION.toSeconds()
                + " seconds pause to view dice.");

        // Ensure any previous pause is stopped before starting a new one
        if (diceResultDisplayPause != null) {
            diceResultDisplayPause.stop();
        }

        isInDiceResultPause = true;
        diceResultDisplayPause = new PauseTransition(DICE_RESULT_VIEW_DURATION);
        diceResultDisplayPause.setOnFinished(event -> {
            isInDiceResultPause = false;
            log.info("TimeDiceComponent", DICE_RESULT_VIEW_DURATION.toSeconds()
                + "s dice view pause finished. Waiting for build event to start countdown.");
        });
        diceResultDisplayPause.play();
    }

    /**
     * Adds a KeyFrame to the given timeline that initiates the stopping sequence (countdown) for
     * the specified nixie.
     *
     * @param timeline       The Timeline to which the KeyFrame will be added.
     * @param nixiePos       The position index (0-3) of the nixie tube.
     * @param nixieNum       The final digit (0-9) to be displayed on the nixie tube after
     *                       countdown.
     * @param stopMultiplier An integer multiplier for DICE_STOP, determining the delay before this
     *                       nixie begins its stopping sequence.
     * @param isLastStop     A boolean indicating if this is the last nixie tube in the overall
     *                       sequence. If true, completing this nixie's countdown will mark the
     *                       entire dice animation as complete.
     */
    private void addNixieStopToTimeline(Timeline timeline, int nixiePos, int nixieNum,
        int stopMultiplier, boolean isLastStop) {
        timeline.getKeyFrames().add(new KeyFrame(DICE_STOP.multiply(stopMultiplier), ev -> {
            stopped[nixiePos] = true; // Stop random shuffling for this nixie immediately

            log.info("TimeDiceComponent: Nixie Countdown Start",
                "Nixie " + nixiePos + " starting countdown to " + nixieNum + ". Stop Multiplier: "
                    + stopMultiplier);

            Timeline countdownEffectTimeline = new Timeline();
            final int startDigit = 9; // Countdown from 9

            // Ensure nixieNum is within valid range 0-9 for countdown logic
            final int targetDigit = Math.max(0, Math.min(9, nixieNum));

            // Loop from startDigit down to targetDigit
            // If targetDigit is 9, k=0 is the only iteration, currentDigitToShow is 9.
            // If targetDigit is 0, k goes from 0 to 9, showing 9, 8, ..., 0.
            for (int k = 0; k <= (startDigit - targetDigit); k++) {
                final int currentDigitToShow = startDigit - k;
                Duration delayForThisStep = COUNTDOWN_STEP_INTERVAL.multiply(k);

                KeyFrame kf = new KeyFrame(delayForThisStep, event -> {
                    loadNixie(nixiePos, currentDigitToShow);
                    // log.debug("TimeDiceComponent: Nixie Countdown", "Nixie " + nixiePos + " showing " + currentDigitToShow);

                    if (currentDigitToShow
                        == targetDigit) { // This is the final digit for this nixie's countdown
                        storeLastDiceValue(nixiePos, targetDigit); // Store the actual target digit
                        log.info("TimeDiceComponent: Nixie " + nixiePos + " Countdown Finished",
                            "Stopped at " + targetDigit);

                        if (isLastStop) {
                            // This is the last nixie (e.g., nixiePos == 3) AND its countdown has finished.
                            completeOverallAnimation();
                        }
                    }
                });
                countdownEffectTimeline.getKeyFrames().add(kf);
            }
            countdownEffectTimeline.play();
        }));
    }

    /**
     * Loads and sets a nixie image for the given position and digit. The image path is constructed
     * using IMAGE_PATH_FORMAT and the nixieNum.
     *
     * @param nixiePos The position index (0-3) of the nixie tube to update.
     * @param nixieNum The digit (0-9) to display on the nixie tube.
     * @throws IllegalArgumentException if nixiePos is not 0, 1, 2, or 3.
     * @throws NullPointerException     if the image resource cannot be found.
     */
    private void loadNixie(int nixiePos, int nixieNum) {
        Image img = new Image(Objects.requireNonNull(
            getClass().getResourceAsStream(String.format(IMAGE_PATH_FORMAT, nixieNum))));
        switch (nixiePos) {
            case 0:
                nixie0.setImage(img);
                break;
            case 1:
                nixie1.setImage(img);
                break;
            case 2:
                nixie2.setImage(img);
                break;
            case 3:
                nixie3.setImage(img);
                break;
            default:
                throw new IllegalArgumentException("Invalid nixie position: " + nixiePos);
        }
    }

    /**
     * Returns the duration in milliseconds for the initial shuffle interval.
     *
     * @return The initial shuffle interval in milliseconds.
     */
    public static double getDiceResultViewDurationMilli() {
        return DICE_RESULT_VIEW_DURATION.toMillis();
    }

    /**
     * Returns the duration in milliseconds for the entire dice animation, including stopping
     * intervals.
     *
     * @return The total animation duration in milliseconds.
     */
    public static double getDiceAnimationCompleteMilli() {
        return DICE_ANIMATION_COMPLETE.toMillis();
    }

    /**
     * Returns the total time in milliseconds for the entire game turn, including countdown and dice
     * result view.
     *
     * @return The total time in milliseconds.
     */
    public Duration getTimeLeftDuration() {
        return currentTime;
    }

    /**
     * Returns whether the clock dice button was clicked.
     *
     * @return true if the button was clicked, false otherwise.
     */
    public static boolean getClickedButton() {
        return clickedButton;
    }

    /**
     * Sets the clickedButton flag to indicate whether the clock dice button was clicked.
     *
     * @param clickedButton true if the button was clicked, false otherwise.
     */
    public static void setClickedButton(boolean clickedButton) {
        TimeDiceComponent.clickedButton = clickedButton;
    }

    /**
     * Checks if the final dice result displayed on the nixie tubes matches the expected finalSum.
     * If not, it corrects the display to show the correct values.
     */
    private void checkNixieResult() {
        if (lastDiceVal2 != finalSum / 10 || lastDiceVal3 != finalSum % 10) {
            loadNixie(2, finalSum / 10);
            loadNixie(3, finalSum % 10);
            log.info("TimeDiceComponent: Nixie Result Check",
                "Nixie 2 and 3 updated to final sum: {}",
                finalSum);
        }
    }

    /**
     * Cleans up resources when the component is destroyed. It removes the dispatcher, stops any
     * running timelines and pauses to prevent memory leaks.
     */
    @OnDestroy
    public void destroy() {
        activeGameService.removeDispatcher(this);
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }
        if (offerCountdownTimeline != null) {
            offerCountdownTimeline.stop();
        }
        if (diceResultDisplayPause != null) {
            diceResultDisplayPause.stop();
        }
        if (preCountdownPause != null) {
            preCountdownPause.stop();
        }
        log.info("TimeDiceComponent", "Destroyed");
    }
}
