package br.pucminas.hospital.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.repository.AtendimentoEmergenciaRepository;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.repository.ConsultaRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;

/**
 * Impede dois atendimentos simultaneos do mesmo paciente, entre consulta, procedimento cirurgico e
 * emergencia: nem marcados em periodos que se cruzam, nem em andamento ao mesmo tempo.
 * A internacao fica de fora, porque o paciente internado continua sendo consultado e operado;
 * a internacao em dobro e barrada em {@link InternacaoService}.
 */
@Service
public class DisponibilidadePaciente {

    private final AtendimentoRepository atendimentos;
    private final ConsultaRepository consultas;
    private final ProcedimentoCirurgicoRepository procedimentos;
    private final AtendimentoEmergenciaRepository emergencias;

    public DisponibilidadePaciente(AtendimentoRepository atendimentos, ConsultaRepository consultas,
            ProcedimentoCirurgicoRepository procedimentos, AtendimentoEmergenciaRepository emergencias) {
        this.atendimentos = atendimentos;
        this.consultas = consultas;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
    }

    /** Usado ao agendar ou registrar: nenhum atendimento do paciente pode cruzar o periodo pedido. */
    public void garantirLivre(Long pacienteId, LocalDateTime inicio, int duracaoMinutos) {
        LocalDateTime fim = inicio.plusMinutes(duracaoMinutos);
        if (atendimentos.findByPacienteId(pacienteId).stream().anyMatch(a -> a.sobrepoe(inicio, fim))) {
            throw new AtendimentoIndisponivelException("Paciente ja possui atendimento neste periodo");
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
