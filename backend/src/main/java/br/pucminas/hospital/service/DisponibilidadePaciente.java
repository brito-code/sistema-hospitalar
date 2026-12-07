package br.pucminas.hospital.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.repository.AtendimentoEmergenciaRepository;
import br.pucminas.hospital.repository.ConsultaRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;

/**
 * Impede dois atendimentos simultaneos do mesmo paciente, entre consulta, procedimento cirurgico e
 * emergencia: nem marcados para o mesmo dia e horario, nem em andamento ao mesmo tempo.
 * A internacao fica de fora, porque o paciente internado continua sendo consultado e operado;
 * a internacao em dobro e barrada em {@link InternacaoService}.
 */
@Service
public class DisponibilidadePaciente {

    private final ConsultaRepository consultas;
    private final ProcedimentoCirurgicoRepository procedimentos;
    private final AtendimentoEmergenciaRepository emergencias;

    public DisponibilidadePaciente(ConsultaRepository consultas, ProcedimentoCirurgicoRepository procedimentos,
            AtendimentoEmergenciaRepository emergencias) {
        this.consultas = consultas;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
    }

    /** Usado ao agendar ou registrar. */
    public void garantirLivre(Long pacienteId, LocalDateTime instante) {
        if (consultas.existeConflitoDoPaciente(pacienteId, instante.toLocalDate(), instante.toLocalTime())
                || procedimentos.existeConflitoDoPaciente(pacienteId, instante)
                || emergencias.existeConflitoDoPaciente(pacienteId, instante)) {
            throw new AtendimentoIndisponivelException("Paciente ja possui atendimento neste dia e horario");
        }
    }

    /** Usado ao iniciar: o proprio atendimento ({@code atendimentoId}) nao conta. */
    public void garantirSemOutroEmAndamento(Long pacienteId, Long atendimentoId) {
        if (consultas.existeEmAndamentoDoPaciente(pacienteId, atendimentoId)
                || procedimentos.existeEmAndamentoDoPaciente(pacienteId, atendimentoId)
                || emergencias.existeEmAndamentoDoPaciente(pacienteId, atendimentoId)) {
            throw new AtendimentoIndisponivelException("Paciente ja esta em outro atendimento em andamento");
        }
    }
}
