package com.projectd.nessfit.food.external;

public class ExternalFoodProviderException extends RuntimeException {
    public ExternalFoodProviderException(String message) {
        super(message);
    }

    public ExternalFoodProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
