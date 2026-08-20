package com.seguimientopromotor.exception;

/** La fecha programada de una visita nueva no puede estar en el pasado. */
public class FechaInvalidaException extends RuntimeException {
    public FechaInvalidaException() {
        super("La fecha programada no puede ser anterior a hoy");
    }
}
