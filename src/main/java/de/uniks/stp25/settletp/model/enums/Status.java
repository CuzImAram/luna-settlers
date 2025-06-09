package de.uniks.stp25.settletp.model.enums;

public enum Status {

    ONLINE("online"),
    OFFLINE("offline");

    final String status;

    Status(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

}
