package de.uniks.stp25.settletp.model.enums;

public enum SoundEnum {
    MESSAGE_SOUND("message_sound"),
    MESSAGE_SOUND2("message_sound2"),
    MESSAGE_SOUND3("message_sound3"),
    PLACEMENT_SOUND("placement_sound"),
    LOBBY_JOIN_SOUND("lobby_join_sound"),
    BUTTON_CLICK_SOUND("button_click_sound"),
    WIN_MATCH_SOUND("win_sound");

    final String fileName;

    SoundEnum(String fileName) {
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName + ".wav";
    }
}
