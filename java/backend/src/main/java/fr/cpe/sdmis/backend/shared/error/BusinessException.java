package fr.cpe.sdmis.backend.shared.error;

public abstract class BusinessException extends RuntimeException {

    private final ProblemCode problemCode;
    private final String[] detailArguments;

    protected BusinessException(ProblemCode problemCode, String... detailArguments) {
        super(problemCode + " " + String.join(", ", detailArguments));
        this.problemCode = problemCode;
        this.detailArguments = detailArguments;
    }

    ProblemCode problemCode() {
        return problemCode;
    }

    String[] detailArguments() {
        return detailArguments;
    }
}
