package br.pucminas.hospital.dto;

import java.time.LocalDate;
import java.util.Map;

import br.pucminas.hospital.model.enums.TipoConsulta;

/** Consultas concluidas no periodo, no total e separadas por tipo. */
public record ConsultasRealizadasResponse(LocalDate inicio, LocalDate fim, long total,
        Map<TipoConsulta, Long> porTipo) {
}
