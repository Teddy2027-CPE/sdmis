package fr.cpe.sdmis.backend.radio.gateway;

record SendCommand(String type, Long id, byte[] frame, boolean retry) {

    private static final String TYPE = "SEND";

    static SendCommand ofOrder(long id, byte[] frame) {
        return new SendCommand(TYPE, id, frame, true);
    }

    static SendCommand ofAcknowledgement(byte[] frame) {
        return new SendCommand(TYPE, null, frame, false);
    }
}
