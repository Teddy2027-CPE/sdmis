package fr.cpe.sdmis.backend.radio.gateway;

record StopCommand(String type, long id) {

    StopCommand(long id) {
        this("STOP", id);
    }
}
