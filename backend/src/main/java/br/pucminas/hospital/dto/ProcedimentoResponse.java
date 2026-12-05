package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.enums.StatusProcedimento;

public record ProcedimentoResponse(Long id, Long pacienteId, Long profissionalId, String descricao,
        String tipoCirurgia, String sala, String observacoesPreOperatorias, String observacoesPosOperatorias,
        LocalDateTime dataHoraAgendada, StatusProcedimento status, LocalDateTime dataHoraInicio,
        LocalDateTime dataHoraFim, String observacoes) {

    public static ProcedimentoResponse de(ProcedimentoCirurgico p) {
        return new ProcedimentoResponse(p.getId(), p.getPaciente().getId(), p.getProfissionalResponsavel().getId(),
                p.getDescricao(), p.getTipoCirurgia(), p.getSala(), p.getObservacoesPreOperatorias(),
                p.getObservacoesPosOperatorias(), p.getDataHoraAgendada(), p.getStatus(), p.getDataHoraInicio(),
                p.getDataHoraFim(), p.getObservacoes());
    }
}
