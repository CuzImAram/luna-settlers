package de.uniks.stp25.settletp.model.enums;

public enum SoundEnum {
    MESSAGE_SOUND("message_sound"),
    MESSAGE_SOUND2("message_sound2"),
    MESSAGE_SOUND3("message_sound3"),
    PLACEMENT_SOUND2("placement_sound2"),
    LOBBY_JOIN_SOUND("lobby_join_sound"),
    BUTTON_CLICK_SOUND("button_click_sound");

    final String fileName;

    SoundEnum(String fileName) {
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName + ".wav";
    }
}
