package fr.cpe.sdmis.common.notification;

public record ProposalReady(long interventionId) {

    public static final String CHANNEL = "proposal_ready";

    private static final int FORMAT_VERSION = 1;

    public String toJson() {
        return "{\"v\":%d,\"interventionId\":%d}".formatted(FORMAT_VERSION, interventionId);
    }
}
