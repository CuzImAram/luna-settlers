package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.App;
import java.util.function.Function;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;
import javafx.collections.SetChangeListener;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;

public class ControllerUtil {

  public static <DataType> boolean safeTest(Predicate<DataType> condition, DataType data) {
    try {
      return condition.test(data);
    } catch (Exception e) {
      return false;
    }
  }

  public static <Data> void configureListView(
      App app, ListView<Data> listView, ObservableSet<Data> set, Function<Data, Node> createNode
  ) {
    configureListView(app, listView, set, createNode, false);
  }

  public static <Data> void configureListView(
      App app,
      ListView<Data> listView,
      ObservableSet<Data> set,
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
          if (graphicNode != null) app.destroy(graphicNode);
          graphicNode = null;
          this.data = null;
          setGraphic(null);
        } else {
          if (this.data != data) {
            if (graphicNode != null) app.destroy(graphicNode);
            this.data = data;
            graphicNode = createNode.apply(data);
          }
          setGraphic(graphicNode);
        }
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

    listView.setItems(observableSetToList(set));
  }

  public static <Data> ObservableList<Data> observableSetToList(ObservableSet<Data> set) {
    final ObservableList<Data> list = FXCollections.observableArrayList(set);

    set.addListener((SetChangeListener<Data>) change -> {
      if (change.wasAdded()) list.add(change.getElementAdded());
      if (change.wasRemoved()) list.remove(change.getElementRemoved());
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
          if (node instanceof ScrollBar sb && sb.getOrientation() == Orientation.VERTICAL) {
            sb.setValue(sb.getMax());
          }
        }
      });
    });
  }

}
