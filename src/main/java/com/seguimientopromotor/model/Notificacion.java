package com.seguimientopromotor.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones",
       indexes = {
           @Index(name = "idx_notif_destinatario", columnList = "destinatario_email, leida"),
           @Index(name = "idx_notif_fecha", columnList = "fecha")
       })
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "destinatario_email")
    private String destinatarioEmail;

    private String titulo;
    private String mensaje;
    private String url;       // a dónde navega el clic (p.ej. /registro-visitas)
    private String tipo;      // VISITA, EVIDENCIA, ALUMNO, SISTEMA — define el icono
    private boolean leida;
    private LocalDateTime fecha;
}
