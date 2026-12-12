package sn.isep.marketplace.service.exception;

public class CategorieNonSupprimableException extends RuntimeException {
    public CategorieNonSupprimableException(String message) {
        super(message);
    }

    public CategorieNonSupprimableException(String message, Throwable cause) {
        super(message, cause);
    }
}
