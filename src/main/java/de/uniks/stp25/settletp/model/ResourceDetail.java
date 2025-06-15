package de.uniks.stp25.settletp.model;

import javafx.scene.image.Image;

public class ResourceDetail {
     public final String labelText;
     public final Image image;
     public ResourceDetail(String labelText, Image image) {
         this.labelText = labelText;
         this.image = image;
     }

    public String getLabelText() {
        return labelText;
    }

    public Image getImage() {
        return image;
    }
}
