package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.enums.StatusProcedimento;

/** Item da lista de procedimentos realizados por um cirurgiao. */
public record ProcedimentoDoCirurgiaoResponse(Long id, LocalDateTime dataHoraAgendada, StatusProcedimento status,
        Long pacienteId, String pacienteNome, String descricao) {

    public static ProcedimentoDoCirurgiaoResponse de(ProcedimentoCirurgico p) {
        return new ProcedimentoDoCirurgiaoResponse(p.getId(), p.getDataHoraAgendada(), p.getStatus(),
                p.getPaciente().getId(), p.getPaciente().getNome(), p.getDescricao());
    }
}
