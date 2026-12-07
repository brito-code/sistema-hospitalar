package br.pucminas.hospital.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.repository.AtendimentoEmergenciaRepository;
import br.pucminas.hospital.repository.ConsultaRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;

/**
 * Uma unica verificacao de horario do profissional, valendo para consulta,
 * procedimento cirurgico e emergencia.
 */
@Service
public class DisponibilidadeProfissional {

    private final ConsultaRepository consultas;
    private final ProcedimentoCirurgicoRepository procedimentos;
    private final AtendimentoEmergenciaRepository emergencias;

    public DisponibilidadeProfissional(ConsultaRepository consultas, ProcedimentoCirurgicoRepository procedimentos,
            AtendimentoEmergenciaRepository emergencias) {
        this.consultas = consultas;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
    }

    public void garantirLivre(Long profissionalId, LocalDateTime instante) {
        if (ocupado(profissionalId, instante)) {
            throw new AtendimentoIndisponivelException("Profissional ja possui atendimento neste dia e horario");
        }
    }

    public boolean ocupado(Long profissionalId, LocalDateTime instante) {
        return consultas.existeConflito(profissionalId, instante.toLocalDate(), instante.toLocalTime())
                || procedimentos.existeConflito(profissionalId, instante)
                || emergencias.existeConflito(profissionalId, instante);
    }
}
