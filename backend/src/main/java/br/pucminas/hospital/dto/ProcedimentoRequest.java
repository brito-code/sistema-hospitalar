package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProcedimentoRequest(
        @NotNull Long pacienteId,
        @NotNull Long profissionalId,
        @NotBlank String descricao,
        @NotBlank String tipoCirurgia,
        @NotNull Long salaId,
        String observacoesPreOperatorias,
        @NotNull LocalDateTime dataHoraAgendada,
        @Positive Integer duracaoPrevistaMinutos) {
}
