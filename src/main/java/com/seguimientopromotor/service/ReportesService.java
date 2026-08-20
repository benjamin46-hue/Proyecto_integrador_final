package com.seguimientopromotor.service;

import com.seguimientopromotor.dto.response.ReportesDto;
import java.time.LocalDate;

public interface ReportesService {
    ReportesDto generarReporte(LocalDate desde, LocalDate hasta, String promotor);
    default ReportesDto generarReporte() { return generarReporte(null, null, null); }
}
