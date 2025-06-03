package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.BuildingType;

/**
 * Thin wrapper presetting BuildingComponent to SETTLEMENT.
 */
@org.fulib.fx.annotation.controller.Component
public class SettlementComponent extends BuildingComponent {

    @javax.inject.Inject
    public SettlementComponent() {
        setBuildingType(BuildingType.SETTLEMENT);
    }
}
