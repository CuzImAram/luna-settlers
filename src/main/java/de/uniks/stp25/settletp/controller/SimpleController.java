package de.uniks.stp25.settletp.controller;

import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;

public class SimpleController {

    @Inject
    public FulibFxApp app;

    // reference to the main app thread
    public Scheduler fx_Scheduler = FulibFxApp.FX_SCHEDULER;

    // manages the lifecycle of RxJava subscriptions
    public CompositeDisposable disposables = new CompositeDisposable();

    @Inject
    public SimpleController() {
        // Constructor for Dagger injection
    }

    /**
     * Initializes the controller. This method is called when the controller is created. It can be
     * used to set up any necessary resources or state.
     */
    public void init() {
        disposables.clear();
    }

    /**
     * Cleans up resources when the controller is no longer needed. This method should be called to
     * avoid memory leaks.
     */
    public void dispose() {
        disposables.dispose();
    }

    public CompositeDisposable getDisposables() {
        return disposables;
    }
}
