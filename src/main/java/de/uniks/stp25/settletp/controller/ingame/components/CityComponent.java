package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.BuildingType;

/**
 * Wrapper for BuildingComponent configured as CITY.
 */
@org.fulib.fx.annotation.controller.Component
public class CityComponent extends BuildingComponent {

    @javax.inject.Inject
    public CityComponent() {
        setBuildingType(BuildingType.CITY);
    }
}
