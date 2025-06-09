package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Arrays;
import java.util.Objects;
import java.util.Random;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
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
    @FXML // Added FXML annotation
    public Line underLine;

    @Param("parent")
    public HBox parentBox;

    // private Timeline shuffleTimeline; // Removed
    private final Random random = new Random();
    // track which nixies have been stopped
    private final boolean[] stopped = new boolean[4];
    private static final String IMAGE_PATH_FORMAT = "/de/uniks/stp25/settletp/assets/overlay/nixie-%d.png";

    // timing constants
    private static final Duration INITIAL_SHUFFLE_INTERVAL = Duration.millis(
        50); // Start interval
    private static final Duration MAX_SHUFFLE_INTERVAL = Duration.millis(
        200); // Maximum interval
    private static final Duration DURATION_ANIMATION = Duration.seconds(
        4); // Total animation duration
    private static final Duration DICE_STOP = Duration.seconds(
        1); // Interval between each nixie stopping
    private static final Duration TIME_TURN = Duration.seconds(
        90); // Total turn time in sec

    // Countdown timer constants and variables
    private Duration currentTime;
    private Timeline countdownTimeline;
    private boolean isCountdownRunning = false;
    private boolean diceAnimationCompleted = false;

    // Store last dice values for hover exit
    private int lastDiceVal0, lastDiceVal1, lastDiceVal2, lastDiceVal3;
    private boolean isHoveringClockDice = false; // flag for hover state

    // Fields for dynamic shuffle interval
    private boolean isShufflingActive = false;
    private long animationStartTimeNanos;

    /**
     * Constructor for the TimeDiceComponent. This constructor is used by the Dagger dependency
     * injection framework.
     */
    @Inject
    public TimeDiceComponent() {
    }

    /**
     * Called when the component is rendered by the FulibFX framework. This method adds the
     * component to its parent, initializes the underline visibility, sets up mouse event handlers
     * for the clock dice, and starts the initial countdown.
     */
    @OnRender
    public void render() {
        parentBox.getChildren().add(this);

        underLine.setVisible(false); // Ensure line is initially invisible

        initializeTimerAndStartCountdown();

        clockDice.setOnMouseEntered(event -> {
            if (isCountdownRunning) { // Only show hover effect if timer is running
                isHoveringClockDice = true; // Set hover flag
                if (underLine != null) {
                    underLine.setVisible(true);
                }
                // Set nixies to 0 only if timer is running and dice are not actively shuffling
                if (!isShufflingActive) { // Changed from shuffleTimeline check
                    loadNixie(0, 0);
                    loadNixie(1, 0);
                    loadNixie(2, 0);
                    loadNixie(3, 0);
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
            // Enhanced logging for better state understanding on click
            String shuffleStatus =
                isShufflingActive ? "ACTIVE" : "INACTIVE"; // Updated logging for shuffle status
            log.info("TimeDiceComponent: Clock dice clicked",
                "Current State: isCountdownRunning=" + isCountdownRunning +
                    ", diceAnimationCompleted=" + diceAnimationCompleted +
                    ", shuffleTimelineStatus=" + shuffleStatus);

            if (isCountdownRunning) {
                log.info("TimeDiceComponent: Countdown",
                    "Stopping countdown and starting dice animation");
                stopCountdownLogic();
                startAnimation();
            } else if (diceAnimationCompleted) {
                log.info("TimeDiceComponent: Dice animation", "Completed, restarting countdown");
                initializeTimerAndStartCountdown();
            } else {
                // This block handles cases where:
                // 1. Timer has run out (isCountdownRunning=false, diceAnimationCompleted=false, shuffleTimeline likely not RUNNING).
                // 2. Dice animation is currently in progress (startAnimation() will handle this by returning if already RUNNING).
                log.info("TimeDiceComponent: Countdown",
                    "Not running and dice not completed, Attempting to start dice animation");
                startAnimation();
            }
        });
    }

    /**
     * Initializes the countdown timer to the full turn duration (TIME_TURN) and then starts the
     * countdown logic.
     */
    private void initializeTimerAndStartCountdown() {
        log.info("TimeDiceComponent: Timer",
            "Initializing and starting countdown from " + TIME_TURN);
        currentTime = TIME_TURN;
        startOrRestartCountdownLogic();
    }

    /**
     * Manages the core countdown mechanism. If a countdown timeline already exists, it is stopped.
     * Ensures currentTime is valid (resets to TIME_TURN if not). Creates a new Timeline that
     * triggers every second: - Decrements currentTime. - Updates the nixie display. - If
     * currentTime reaches zero, stops the countdown and starts the dice animation. Sets the
     * timeline to run indefinitely and starts it. Updates countdown state flags.
     */
    private void startOrRestartCountdownLogic() {
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }
        // Ensure currentTime is set before starting, typically by initializeTimerAndStartCountdown
        if (currentTime == null || currentTime.toMillis() <= 0) {
            log.info("TimeDiceComponent: Timer",
                "Current time is zero or invalid, resetting to TIME_TURN for countdown");
            currentTime = TIME_TURN;
        }
        updateNixieTimeDisplay(currentTime);

        countdownTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            currentTime = currentTime.subtract(Duration.seconds(1));
            updateNixieTimeDisplay(currentTime);
            if (currentTime.toMillis() <= 0) {
                stopCountdownLogic();
                log.info("TimeDiceComponent: Timer", "Time's up!");
                startAnimation(); // Automatically start dice animation when time is up
            }
        }));
        countdownTimeline.setCycleCount(Timeline.INDEFINITE);
        countdownTimeline.play();
        isCountdownRunning = true;
        diceAnimationCompleted = false; // Reset this flag whenever countdown starts/restarts
        log.info("TimeDiceComponent: Timer",
            "Countdown started/restarted. isCountdownRunning=true, diceAnimationCompleted=false");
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
        if (isHoveringClockDice && isCountdownRunning) {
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
        if (isShufflingActive) { // Changed from shuffleTimeline check
            log.info("TimeDiceComponent: Dice Animation",
                "Animation (shuffling) already active, returning");
            return;
        }
        // Reset stopped flags for dice animation
        Arrays.fill(stopped, false);
        diceAnimationCompleted = false; // Crucial: ensure this is false when dice animation (re)starts
        log.info("TimeDiceComponent: Dice Animation", "Starting. diceAnimationCompleted=false");

        // Hide the line and reset hover flag when animation starts
        if (underLine != null) {
            underLine.setVisible(false);
        }
        isHoveringClockDice = false;

        this.animationStartTimeNanos = System.nanoTime(); // Record animation start time
        isShufflingActive = true; // Set shuffling as active
        performShuffleStep(); // Start the dynamic shuffle

        PauseTransition pause = getPauseTransition();
        pause.play();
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
            log.info("TimeDiceComponent: Dice Animation",
                "Initial pause finished, starting nixie stop sequence");
            final int finalSum = random.nextInt(11) + 2; // Sum from 2 to 12

            Timeline stopTimeline = new Timeline();
            // Stop multipliers are 0, 1, 2, 3 for delays of 0s, 1s, 2s, 3s after PAUSE_DURATION
            addNixieStopToTimeline(stopTimeline, 0, 0, 0, false);
            addNixieStopToTimeline(stopTimeline, 1, 0, 1, false);
            addNixieStopToTimeline(stopTimeline, 2, finalSum / 10, 2, false);
            addNixieStopToTimeline(stopTimeline, 3, finalSum % 10, 3, true); // Last stop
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
        Duration elapsedTime = Duration.millis(
            (nowNanos - this.animationStartTimeNanos) / 1_000_000.0);

        shuffleAllDigits(); // Perform one shuffle

        // Calculate the next shuffle delay based on exponential interpolation over DURATION_ANIMATION
        double AnimationDurationMillis = DURATION_ANIMATION.toMillis();
        double initialIntervalMillis = INITIAL_SHUFFLE_INTERVAL.toMillis();
        double maxIntervalMillis = MAX_SHUFFLE_INTERVAL.toMillis();

        double progress = 0.0;
        if (AnimationDurationMillis > 0) { // Avoid division by zero
            progress = elapsedTime.toMillis() / AnimationDurationMillis;
        }
        progress = Math.max(0.0, Math.min(1.0, progress)); // Clamp progress to [0, 1]

        // Exponential interpolation for smoother slowing down
        double calculatedIntervalMillis = initialIntervalMillis * Math.pow(maxIntervalMillis / initialIntervalMillis, progress);
        Duration nextShuffleDelay = Duration.millis(
            Math.max(1.0, calculatedIntervalMillis)); // Ensure positive delay

        // Schedule the next shuffle step if still active.
        if (isShufflingActive) {
            Timeline nextStepTimeline = new Timeline(
                new KeyFrame(nextShuffleDelay, e -> performShuffleStep()));
            nextStepTimeline.play();
        }
    }

    /**
     * Shuffles the digits on all nixie tubes that have not yet been "stopped". For each nixie tube
     * where its corresponding 'stopped' flag is false, a random digit (0-9) is loaded and
     * displayed.
     */
    private void shuffleAllDigits() {
        if (!stopped[0]) {
            loadNixie(0, random.nextInt(10));
        }
        if (!stopped[1]) {
            loadNixie(1, random.nextInt(10));
        }
        if (!stopped[2]) {
            loadNixie(2, random.nextInt(10));
        }
        if (!stopped[3]) {
            loadNixie(3, random.nextInt(10));
        }
    }

    /**
     * Adds a KeyFrame to the given timeline that stops the specified nixie at a certain time, sets
     * its digit, and optionally stops the shuffle animation if this is the last nixie.
     *
     * @param timeline       The Timeline to which the KeyFrame will be added.
     * @param nixiePos       The position index (0-3) of the nixie tube to be stopped.
     * @param nixieNum       The final digit (0-9) to be displayed on the stopped nixie tube.
     * @param stopMultiplier An integer multiplier for DICE_STOP, determining the delay before this
     *                       nixie stops.
     * @param isLastStop     A boolean indicating if this is the last nixie tube to be stopped in
     *                       the sequence. If true, isShufflingActive is set to false and
     *                       diceAnimationCompleted to true.
     */
    private void addNixieStopToTimeline(Timeline timeline, int nixiePos, int nixieNum,
        int stopMultiplier, boolean isLastStop) {
        timeline.getKeyFrames().add(new KeyFrame(DICE_STOP.multiply(stopMultiplier), ev -> {
            stopped[nixiePos] = true;
            loadNixie(nixiePos, nixieNum);
            log.info("TimeDiceComponent: Nixie Stop",
                "Nixie " + nixiePos + " stopped at " + nixieNum + ". Stop Multiplier: "
                    + stopMultiplier);

            // Store the final values for hover exit restoration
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

            if (isLastStop) {
                isShufflingActive = false; // Stop the shuffling loop
                diceAnimationCompleted = true;
                log.info("TimeDiceComponent: Dice Animation",
                    "All nixies stopped. Dice Animation Complete. Click clock to restart timer. diceAnimationCompleted=true");
            }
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
}

