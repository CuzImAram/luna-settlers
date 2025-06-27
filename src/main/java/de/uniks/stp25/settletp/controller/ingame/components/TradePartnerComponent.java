package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;


@Component(view = "TradePartnerComponent.fxml")
public class TradePartnerComponent extends StackPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(TradePartnerComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public HBox tradePartnerPane;
    @FXML
    public HBox resourceContainer;
    @FXML
    public Button tradeButton;

    /* __________ Injects __________ */
    @Inject
    App app;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public Provider<TradeResourceComponent> tradeResourceProvider;

    /* __________ Params __________ */
    @Param("parentOverlay")
    StackPane overlayPane;
    @Param
    Player partner;

    /* __________ Vars __________ */
    private final CompositeDisposable disposables = new CompositeDisposable();

    /* __________ Constructor __________ */
    @Inject
    public TradePartnerComponent() {
    }

    /* __________ Methods __________ */
    @OnRender
    public void render() {
    }

    /* __________ Destroy __________ */
    @OnDestroy
    public void destroy() {
        log.info("TradePartnerComponent", "TradePartnerComponent destroyed.");
        if (!disposables.isDisposed()) {
            disposables.dispose();
        }
        overlayPane.getChildren().remove(this);
    }
}
