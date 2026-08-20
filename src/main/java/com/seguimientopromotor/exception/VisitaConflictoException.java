package com.seguimientopromotor.exception;

/** El promotor ya tiene otra visita pendiente programada en la misma fecha y hora. */
public class VisitaConflictoException extends RuntimeException {
    public VisitaConflictoException(String promotor) {
        super("El promotor " + promotor + " ya tiene una visita pendiente en esa fecha y hora");
    }
}
