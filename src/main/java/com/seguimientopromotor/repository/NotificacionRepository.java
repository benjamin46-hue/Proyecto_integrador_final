package com.seguimientopromotor.repository;

import com.seguimientopromotor.model.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findTop15ByDestinatarioEmailOrderByFechaDesc(String email);

    long countByDestinatarioEmailAndLeidaFalse(String email);

    @Modifying
    @Query("update Notificacion n set n.leida = true where n.destinatarioEmail = :email and n.leida = false")
    void marcarTodasLeidas(@Param("email") String email);
}
