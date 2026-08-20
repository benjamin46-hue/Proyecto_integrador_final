package com.seguimientopromotor.dto.request;

import com.seguimientopromotor.model.Alumno;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlumnoRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    private String apellido;

    @NotBlank(message = "El DNI es obligatorio")
    @Pattern(regexp = "\\d{8}", message = "El DNI debe tener 8 dígitos")
    private String dni;

    @Pattern(regexp = "|9\\d{8}", message = "El teléfono debe tener 9 dígitos y empezar en 9")
    private String telefono;

    @Email(message = "El correo no tiene un formato válido")
    private String correo;

    private String gradoSeccion;
    private String carreraInteres;

    @NotBlank(message = "El colegio es obligatorio")
    private String colegioNombre;

    private String promotorNombre;
    private Alumno.NivelInteres nivelInteres;
}
