package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.App;
import java.util.Comparator;
import java.util.function.Function;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;
import javafx.collections.SetChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.paint.Color;
import javax.xml.crypto.Data;

public class ControllerUtil {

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
     * Creates a ColorAdjust based on a hex color.
     * @param hexColor the hex color string (e.g., "#RRGGBB" or "#RRGGBBAA").
     * @return a ColorAdjust configured to approximate the hex color.
     */
    public static ColorAdjust createColorAdjustFromHex(String hexColor) {
        // Parse the color
        Color color = Color.web(hexColor);

        // Convert to HSV (Hue, Saturation, Value)
        double hue = color.getHue() / 360.0; // JavaFX hue range is 0 to 360, convert to -1 to 1
        double saturation = color.getSaturation(); // Directly use the saturation
        double brightness = color.getBrightness(); // Directly use the brightness

        // Create ColorAdjust
        ColorAdjust colorAdjust = new ColorAdjust();
        colorAdjust.setHue(hue * 2 - 1); // Map [0, 1] to [-1, 1]
        colorAdjust.setSaturation(saturation);
        colorAdjust.setBrightness(brightness - 0.5); // Center brightness at 0

        return colorAdjust;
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
}
