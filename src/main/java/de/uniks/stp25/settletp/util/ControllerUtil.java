package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;
import javafx.collections.SetChangeListener;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.fulib.fx.FulibFxApp;

public class ControllerUtil {


    /**
     * @param event    Event to subscribe changes
     * @param onEvent  What to do for all events (e.g. log message)
     * @param onAdd    What to do, if a create Event is sent
     * @param onUpdate What to do, if an update Event is sent
     * @param onRemove What to do, if a remove Event is sent
     * @param onError  What to do, if an error occurs
     * @param <T>      EventType (e.g. User, Game)
     * @return Disposable to dispose
     */
    public static <T> Disposable subscribeEvent(Observable<Event<T>> event,
        Consumer<Event<T>> onEvent, Consumer<Event<T>> onAdd, Consumer<Event<T>> onUpdate,
        Consumer<Event<T>> onRemove, Consumer<Throwable> onError) {
        return event.observeOn(FulibFxApp.FX_SCHEDULER).subscribe(evt -> {
                if (evt != null && evt.data() != null) {
                    onEvent.accept(evt);
                    if (evt.event().contains("created")) {
                        onAdd.accept(evt);
                    } else if (evt.event().contains("updated")) {
                        onUpdate.accept(evt);
                    } else if (evt.event().contains("deleted")) {
                        onRemove.accept(evt);
                    }
                }
            }, onError::accept
        );
    }

    /**
     * @param event    Event to subscribe changes
     * @param onAdd    What to do, if a create Event is sent
     * @param onUpdate What to do, if an update Event is sent
     * @param onRemove What to do, if a remove Event is sent
     * @param onError  What to do, if an error occurs
     * @param <T>      EventType (e.g. User, Game)
     * @return Disposable to dispose
     */
    public static <T> Disposable subscribeEvent(Observable<Event<T>> event,
        Consumer<Event<T>> onAdd, Consumer<Event<T>> onUpdate, Consumer<Event<T>> onRemove,
        Consumer<Throwable> onError) {
        return subscribeEvent(event, evt -> {
        }, onAdd, onUpdate, onRemove, onError);
    }

    /**
     * Configures a Listview to display and update the Contents of the passed list
     *
     * @param app        App that destroys the node
     * @param listView   ListView to add the Children to
     * @param list       List of Data that is required for the Components
     * @param createNode Function how to create the Node
     * @param comparator How the List should be sorted
     */
    public static <Data> void configureListView(
        App app, ListView<Data> listView, ObservableList<Data> list,
        Function<Data, Node> createNode, Comparator<Data> comparator
    ) {
        configureListView(app, listView, list, createNode, comparator, false);
    }

    /**
     * This time without ListView
     *
     * @param app        App that destroys the node
     * @param listView   ListView to add the Children to
     * @param list       List of Data that is required for the Components
     * @param createNode Function how to create the Node
     */
    public static <Data> void configureListView(
            App app, ListView<Data> listView, ObservableList<Data> list,
            Function<Data, Node> createNode
    ) {
        configureListView(app, listView, list, createNode,true);
    }

    /**
     * Configures a Listview to display and update the Contents of the passed list
     *
     * @param app            App that destroys the node
     * @param listView       ListView to add the Children to
     * @param list           List of Data that is required for the Components
     * @param createNode     Function how to create the Node
     * @param comparator     How the List should be sorted
     * @param scrollToBottom Whether the list should scroll to the bottom on initialization
     */
    public static <Data> void configureListView(
        App app,
        ListView<Data> listView,
        ObservableList<Data> list,
        Function<Data, Node> createNode,
        Comparator<Data> comparator,
        boolean scrollToBottom
    ) {
        listView.setCellFactory(param -> new ListCell<>() {
            private Node graphicNode;
            private Data data;
            private boolean shouldScrollToBottom = scrollToBottom;

            @Override
            protected void updateItem(Data data, boolean empty) {
                super.updateItem(data, empty);

                if (empty || data == null) {
                    if (graphicNode != null) {
                        app.destroy(graphicNode);
                    }
                    graphicNode = null;
                    this.data = null;
                    setGraphic(null);
                } else {
                    if (this.data != data) {
                        if (graphicNode != null) {
                            app.destroy(graphicNode);
                        }
                        this.data = data;
                        graphicNode = createNode.apply(data);
                    }
                    setGraphic(graphicNode);
                }
                setPrefWidth(listView.getWidth() - 60); // Subtracting padding
                setMaxWidth(listView.getWidth() - 60);
                setStyle("-fx-background-color: transparent;");
            }

            @Override
            protected void layoutChildren() {
                super.layoutChildren();

                // If this is the last item, scroll to it after it's been laid out
                if (shouldScrollToBottom && getIndex() == getListView().getItems().size() - 1) {
                    shouldScrollToBottom = false;
                    Platform.runLater(() -> getListView().scrollTo(getIndex()));
                }
            }
        });

        SortedList<Data> sortedList = new SortedList<>(list, comparator);

        listView.setItems(sortedList);
    }

    /**
     * Configures a Listview to display and update the Contents of the passed list
     *
     * @param app            App that destroys the node
     * @param listView       ListView to add the Children to
     * @param list           List of Data that is required for the Components
     * @param createNode     Function how to create the Node
     * @param scrollToBottom Whether the list should scroll to the bottom on initialization
     */
    public static <Data> void configureListView(
            App app,
            ListView<Data> listView,
            ObservableList<Data> list,
            Function<Data, Node> createNode,
            boolean scrollToBottom
    ) {
        listView.setCellFactory(param -> new ListCell<>() {
            private Node graphicNode;
            private Data data;
            private boolean shouldScrollToBottom = scrollToBottom;

            @Override
            protected void updateItem(Data data, boolean empty) {
                super.updateItem(data, empty);

                if (empty || data == null) {
                    if (graphicNode != null) {
                        app.destroy(graphicNode);
                    }
                    graphicNode = null;
                    this.data = null;
                    setGraphic(null);
                } else {
                    if (this.data != data) {
                        if (graphicNode != null) {
                            app.destroy(graphicNode);
                        }
                        this.data = data;
                        graphicNode = createNode.apply(data);
                    }
                    setGraphic(graphicNode);
                }
                setPrefWidth(listView.getWidth() - 60); // Subtracting padding
                setMaxWidth(listView.getWidth() - 60);
                setStyle("-fx-background-color: transparent;");
            }

            @Override
            protected void layoutChildren() {
                super.layoutChildren();

                // If this is the last item, scroll to it after it's been laid out
                if (shouldScrollToBottom && getIndex() == getListView().getItems().size() - 1) {
                    shouldScrollToBottom = false;
                    Platform.runLater(() -> getListView().scrollTo(getIndex()));
                }
            }
        });

        SortedList<Data> sortedList = new SortedList<>(list);

        listView.setItems(sortedList);
    }

    public static <Data> ObservableList<Data> observableSetToList(ObservableSet<Data> set) {
        final ObservableList<Data> list = FXCollections.observableArrayList(set);

        set.addListener((SetChangeListener<Data>) change -> {
            if (change.wasAdded()) {
                list.add(change.getElementAdded());
            }
            if (change.wasRemoved()) {
                list.remove(change.getElementRemoved());
            }
        });

        return list;
    }

    public static void scrollToBottom(ListView<?> listView) {
        Platform.runLater(() -> {
            listView.applyCss();
            listView.layout();

            // Delay again to allow final layout to settle
            Platform.runLater(() -> {
                listView.layout(); // Ensure cell heights are now final

                for (Node node : listView.lookupAll(".scroll-bar")) {
                    if (node instanceof ScrollBar sb
                        && sb.getOrientation() == Orientation.VERTICAL) {
                        sb.setValue(sb.getMax());
                    }
                }
            });
        });
    }

    /**
     * Returns a tinted copy of the supplied image by multiplying each pixel’s RGB values with the
     * respective channels of the given {@code tint} color. Alpha is preserved so transparency of
     * the original texture remains untouched.
     */
    public static Image tintImage(Image src, Color tint) {
        if (src == null || tint == null) {
            return src;
        }
        int width = (int) src.getWidth();
        int height = (int) src.getHeight();
        WritableImage dest = new WritableImage(width, height);
        PixelReader reader = src.getPixelReader();
        PixelWriter writer = dest.getPixelWriter();

        double rTint = tint.getRed();
        double gTint = tint.getGreen();
        double bTint = tint.getBlue();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = reader.getColor(x, y);
                Color newC = new Color(
                    c.getRed() * rTint,
                    c.getGreen() * gTint,
                    c.getBlue() * bTint,
                    c.getOpacity());
                writer.setColor(x, y, newC);
            }
        }
        return dest;
    }

    /**
     * Darkens a hex color
     *
     * @param originalColor Hex color to darken
     * @return Darker Hex color
     */
    public static String darkenHexColor(String originalColor) {
        Color color = Color.web(originalColor).darker();
        int red = (int) (color.getRed() * 255);
        int green = (int) (color.getGreen() * 255);
        int blue = (int) (color.getBlue() * 255);
        return String.format("#%02X%02X%02X", red, green, blue);
    }

    public static void fadeInTooltip(Tooltip tooltip) {
        if (tooltip.getScene() != null && tooltip.getScene().getRoot() != null) {
            tooltip.getScene().getRoot().setOpacity(0);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(250), tooltip.getScene().getRoot());
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        }
    }

    public static void fadeOutTooltip(Tooltip tooltip, Runnable onFinished) {
        if (tooltip.getScene() != null && tooltip.getScene().getRoot() != null) {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(250), tooltip.getScene().getRoot());
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(e -> {
                if (onFinished != null) onFinished.run();
            });
            fadeOut.play();
        } else {
            if (onFinished != null) onFinished.run();
        }
    }
}
