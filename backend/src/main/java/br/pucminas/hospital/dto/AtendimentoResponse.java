package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.enums.Modalidade;

/** Visao comum de qualquer atendimento, para as listagens que misturam modalidades. */
public record AtendimentoResponse(Long id, Modalidade modalidade, Long pacienteId, Long profissionalId,
        LocalDateTime dataReferencia, String situacao, String observacoes) {

    public static AtendimentoResponse de(Atendimento a) {
        return new AtendimentoResponse(a.getId(), a.getModalidade(), a.getPaciente().getId(),
                a.getProfissionalResponsavel().getId(), a.getDataReferencia(), a.getSituacao(), a.getObservacoes());
    }
}
