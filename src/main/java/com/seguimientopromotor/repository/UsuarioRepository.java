package com.seguimientopromotor.repository;

import com.seguimientopromotor.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    Optional<Usuario> findFirstByNombre(String nombre);
    List<Usuario> findByEstado(Usuario.EstadoUsuario estado);
    List<Usuario> findByZonaContainingIgnoreCase(String zona);
    long countByEstado(Usuario.EstadoUsuario estado);

    // Promotores activos para el roster de seguimiento GPS (ordenados por nombre)
    List<Usuario> findByRolIgnoreCaseAndEstadoOrderByNombreAsc(String rol, Usuario.EstadoUsuario estado);

    // Búsqueda global (nombre, email o código de empleado)
    List<Usuario> findTop20ByNombreContainingIgnoreCaseOrEmailContainingIgnoreCaseOrCodigoContainingIgnoreCase(
            String nombre, String email, String codigo);

    /** Promotores en el estado dado de los que no existe ningún registro GPS. */
    @Query("""
           select count(u) from Usuario u
           where u.estado = :estado
             and u.rol = 'PROMOTOR'
             and u.id not in (select g.usuario.id from UbicacionGps g where g.usuario is not null)
           """)
    long countPromotoresSinUbicacion(@Param("estado") Usuario.EstadoUsuario estado);
}
