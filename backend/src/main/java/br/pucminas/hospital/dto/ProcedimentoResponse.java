package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.enums.StatusProcedimento;

public record ProcedimentoResponse(Long id, Long pacienteId, Long profissionalId, String descricao,
        String tipoCirurgia, Long salaId, String sala, Integer duracaoMinutos, String observacoesPreOperatorias, String observacoesPosOperatorias,
        LocalDateTime dataHoraAgendada, StatusProcedimento status, LocalDateTime dataHoraInicio,
        LocalDateTime dataHoraFim, String observacoes) {

    public static ProcedimentoResponse de(ProcedimentoCirurgico p) {
        return new ProcedimentoResponse(p.getId(), p.getPaciente().getId(), p.getProfissionalResponsavel().getId(),
                p.getDescricao(), p.getTipoCirurgia(), p.getSala() == null ? null : p.getSala().getId(),
                p.getSala() == null ? null : p.getSala().getNome(), p.getDuracaoMinutos(), p.getObservacoesPreOperatorias(),
                p.getObservacoesPosOperatorias(), p.getDataHoraAgendada(), p.getStatus(), p.getDataHoraInicio(),
                p.getDataHoraFim(), p.getObservacoes());
    }
}
