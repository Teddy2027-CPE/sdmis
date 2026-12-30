package fr.cpe.sdmis.backend.radio.gateway;

record GatewayReport(String type, Long id, String status, Integer emissionCount) {

    private static final int MAXIMUM_EMISSION_COUNT = 4;

    boolean isResult() {
        return "RESULT".equals(type)
                && id != null
                && emissionCount != null
                && emissionCount >= 0
                && emissionCount <= MAXIMUM_EMISSION_COUNT
                && (isAbandoned() || "STOPPED".equals(status));
    }

    boolean isAbandoned() {
        return "ABANDONED".equals(status);
    }
}
