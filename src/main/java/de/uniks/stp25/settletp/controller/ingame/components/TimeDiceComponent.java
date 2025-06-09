package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Arrays;
import java.util.Objects;
import java.util.Random;
import javafx.animation.Animation;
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

    private Timeline shuffleTimeline;
    private final Random random = new Random();
    // track which nixies have been stopped
    private final boolean[] stopped = new boolean[4];
    private static final String IMAGE_PATH_FORMAT = "/de/uniks/stp25/settletp/assets/overlay/nixie-%d.png";

    // timing constants
    private static final Duration SHUFFLE_INTERVAL = Duration.millis(50);
    private static final Duration PAUSE_DURATION = Duration.seconds(
        1); // Pause before dice stopping sequence
    private static final Duration DICE_STOP = Duration.seconds(
        1); // Interval between each nixie stopping
    private static final Duration TIME_TURN = Duration.seconds(90); // Total turn time in sec

    // Countdown timer constants and variables
    private Duration currentTime;
    private Timeline countdownTimeline;
    private boolean isCountdownRunning = false;
    private boolean diceAnimationCompleted = false;

    // Store last dice values for hover exit
    private int lastDiceVal0, lastDiceVal1, lastDiceVal2, lastDiceVal3;
    private boolean isHoveringClockDice = false; // New flag for hover state

    @Inject
    public TimeDiceComponent() {
    }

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
                if (shuffleTimeline == null
                    || shuffleTimeline.getStatus() != Animation.Status.RUNNING) {
                    loadNixie(0, 0);
                    loadNixie(1, 0);
                    loadNixie(2, 0);
                    loadNixie(3, 0);
                }
            }
        });

        clockDice.setOnMouseExited(event -> {
            isHoveringClockDice = false; // Clear hover flag
            if (underLine != null) {
                underLine.setVisible(false); // Always hide line on exit
            }

            // Restore nixie display based on the component's actual current state
            if (shuffleTimeline == null
                || shuffleTimeline.getStatus() != Animation.Status.RUNNING) {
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
            String shuffleStatus = "null";
            if (shuffleTimeline != null) {
                shuffleStatus = shuffleTimeline.getStatus().toString();
            }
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

    private void initializeTimerAndStartCountdown() {
        log.info("TimeDiceComponent: Timer",
            "Initializing and starting countdown from " + TIME_TURN);
        currentTime = TIME_TURN;
        startOrRestartCountdownLogic();
    }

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

    private void stopCountdownLogic() {
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }
        isCountdownRunning = false;
        log.info("TimeDiceComponent: Timer", "Countdown stopped. isCountdownRunning=false");
    }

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


    private void startAnimation() {
        log.info("TimeDiceComponent: Dice Animation", "StartAnimation requested");
        if (shuffleTimeline != null && shuffleTimeline.getStatus() == Animation.Status.RUNNING) {
            log.info("TimeDiceComponent: Dice Animation", "Animation already running, returning");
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

        shuffleTimeline = new Timeline(new KeyFrame(SHUFFLE_INTERVAL, e -> shuffleAllDigits()));
        shuffleTimeline.setCycleCount(Timeline.INDEFINITE);
        shuffleTimeline.play();

        PauseTransition pause = getPauseTransition();
        pause.play();
    }

    @NotNull
    private PauseTransition getPauseTransition() {
        PauseTransition pause = new PauseTransition(PAUSE_DURATION);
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
                if (shuffleTimeline != null) {
                    shuffleTimeline.stop();
                }
                diceAnimationCompleted = true;
                log.info("TimeDiceComponent: Dice Animation",
                    "All nixies stopped. Dice Animation Complete. Click clock to restart timer. diceAnimationCompleted=true");
            }
        }));
    }

    /**
     * Loads and sets a nixie image for the given position and digit.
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
