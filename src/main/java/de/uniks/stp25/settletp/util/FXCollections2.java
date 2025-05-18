package de.uniks.stp25.settletp.util;

import java.util.Objects;
import java.util.function.Function;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import org.fulib.fx.FulibFxApp;

/**
 * Utility methods for JavaFX ObservableList transformations.
 */
public final class FXCollections2 {

    private FXCollections2() {
        // static utility
    }

    /**
     * Creates a lazily maintained ObservableList that maps source elements via the given mapper
     * function. The resulting list stays in sync with the source list when elements are added or
     * removed.
     *
     * @param source the source list
     * @param mapper maps elements of source to elements of target
     * @param <A>    source element type
     * @param <B>    target element type
     * @return an ObservableList<B> that reflects the mapped source
     */
    public static <A, B> ObservableList<B> map(
        ObservableList<A> source,
        Function<? super A, ? extends B> mapper
    ) {
        ObservableList<B> target = FXCollections.observableArrayList();
        // initial population
        for (A a : source) {
            target.add(mapper.apply(a));
        }
        // listen to changes
        source.addListener((ListChangeListener<A>) change -> {
            while (change.next()) {
                if (change.wasRemoved()) {
                    for (A a : change.getRemoved()) {
                        B b = mapper.apply(a);
                        target.removeIf(item -> Objects.equals(item, b));
                    }
                }
                if (change.wasAdded()) {
                    int from = change.getFrom();
                    for (int i = 0; i < change.getAddedSize(); i++) {
                        A a = change.getAddedSubList().get(i);
                        target.add(from + i, mapper.apply(a));
                    }
                }
            }
        });
        return FXCollections.unmodifiableObservableList(target);
    }

    /**
     * Creates an ObservableList<B> that mirrors the source ObservableList<A> in order and size, but
     * asynchronously maps each element through the provided fetcher (e.g. REST call). Items are
     * updated in place when fetched. Removal and insertion are kept in sync.
     *
     * @param source  the source list of A
     * @param fetcher async mapper from A to Observable<B>
     * @param <A>     source type
     * @param <B>     target type
     * @return an ObservableList<B> that updates as source changes and fetch completes
     */
    public static <A, B> ObservableList<B> mapAsyncList(
        ObservableList<A> source,
        Function<? super A, io.reactivex.rxjava3.core.Observable<? extends B>> fetcher
    ) {
        ObservableList<B> target = FXCollections.observableArrayList();
        java.util.List<io.reactivex.rxjava3.disposables.Disposable> subs = new java.util.ArrayList<>();
        // initial placeholders and subscriptions
        for (int i = 0; i < source.size(); i++) {
            target.add(null);
            final int idx = i;
            A a = source.get(i);
            io.reactivex.rxjava3.disposables.Disposable d = fetcher.apply(a)
                .observeOn(org.fulib.fx.FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    b -> target.set(idx, b),
                    err -> System.err.println("Error fetching async item: " + err)
                );
            subs.add(d);
        }
        // listen for source changes
        source.addListener((javafx.collections.ListChangeListener<A>) change -> {
            while (change.next()) {
                if (change.wasRemoved()) {
                    int from = change.getFrom();
                    for (int i = 0; i < change.getRemovedSize(); i++) {
                        target.remove(from);
                        io.reactivex.rxjava3.disposables.Disposable d = subs.remove(from);
                        if (d != null) {
                            d.dispose();
                        }
                    }
                }
                if (change.wasAdded()) {
                    int from = change.getFrom();
                    for (int i = 0; i < change.getAddedSize(); i++) {
                        final int idx = from + i;
                        A a = change.getAddedSubList().get(i);
                        target.add(idx, null);
                        io.reactivex.rxjava3.disposables.Disposable d = fetcher.apply(a)
                            .observeOn(org.fulib.fx.FulibFxApp.FX_SCHEDULER)
                            .subscribe(
                                b -> target.set(idx, b),
                                err -> System.err.println("Error fetching async item: " + err)
                            );
                        subs.add(idx, d);
                    }
                }
            }
        });
        return FXCollections.unmodifiableObservableList(target);
    }

    /**
     * Asynchronously fetches and maps source elements to target values via REST (or any
     * Observable<B>) and keeps a map of source->target in sync. Useful to map e.g. IDs to full
     * models.
     *
     * @param source  source list
     * @param fetcher function returning an Observable of B for each A
     * @param <A>     source element type (key)
     * @param <B>     target element type (value)
     * @return ObservableMap of A->B that updates as source list changes and fetch completes
     */
    public static <A, B> javafx.collections.ObservableMap<A, B> mapAsMap(
        javafx.collections.ObservableList<A> source,
        Function<? super A, io.reactivex.rxjava3.core.Observable<? extends B>> fetcher
    ) {
        javafx.collections.ObservableMap<A, B> map = FXCollections.observableHashMap();
        java.util.Map<A, io.reactivex.rxjava3.disposables.Disposable> subs = new java.util.HashMap<>();
        // helper
        java.util.function.Consumer<A> subscribeEntry = a -> {
            io.reactivex.rxjava3.core.Observable<? extends B> obs = fetcher.apply(a);
            io.reactivex.rxjava3.disposables.Disposable d = obs
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(b -> {
                        System.out.println(
                            "[Debug] FXCollections2.mapAsMap: fetched value for key=" + a + ": " + b);
                        map.put(a, b);
                    },
                    e -> System.err.println(
                        "[Debug] FXCollections2.mapAsMap: error fetching " + a + ": " + e));
            subs.put(a, d);
        };
        // initial
        for (A a : source) {
            subscribeEntry.accept(a);
        }
        // track changes
        source.addListener((javafx.collections.ListChangeListener<A>) change -> {
            while (change.next()) {
                if (change.wasRemoved()) {
                    for (A a : change.getRemoved()) {
                        io.reactivex.rxjava3.disposables.Disposable d = subs.remove(a);
                        if (d != null) {
                            d.dispose();
                        }
                        map.remove(a);
                    }
                }
                if (change.wasAdded()) {
                    for (A a : change.getAddedSubList()) {
                        subscribeEntry.accept(a);
                    }
                }
            }
        });
        return FXCollections.observableMap(map);
    }
}