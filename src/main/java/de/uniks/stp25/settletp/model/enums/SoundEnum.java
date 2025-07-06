package de.uniks.stp25.settletp.model.enums;

public enum SoundEnum {
    MESSAGE_SOUND("message_sound"),
    MESSAGE_SOUND2("message_sound2"),
    MESSAGE_SEND_SOUND("message_send_sound"),
    MESSAGE_RECEIVE_SOUND("message_receive_sound"),
    PLACEMENT_SOUND2("placement_sound2");

    final String fileName;

    SoundEnum(String fileName) {
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName + ".mp3";
    }
}
