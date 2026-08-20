package com.seguimientopromotor.exception;

/**
 * Se lanza al intentar eliminar un usuario que aún tiene visitas o alumnos
 * asociados: borrarlo rompería la integridad referencial (FK empleado_id /
 * promotor_id). La recomendación es suspender la cuenta en lugar de eliminarla.
 */
public class UsuarioConHistorialException extends RuntimeException {
    private final long visitas;
    private final long alumnos;

    public UsuarioConHistorialException(long visitas, long alumnos) {
        super("El usuario tiene " + visitas + " visitas y " + alumnos + " alumnos asociados");
        this.visitas = visitas;
        this.alumnos = alumnos;
    }

    public long getVisitas() { return visitas; }
    public long getAlumnos() { return alumnos; }
}
