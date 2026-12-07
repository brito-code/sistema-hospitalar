package br.pucminas.hospital.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.pucminas.hospital.model.enums.StatusConsulta;

/**
 * Organiza os atendimentos ja ligados ao paciente. Nao e tabela: a chave estrangeira
 * continua em {@link Atendimento}.
 */
public class HistoricoMedico {

    private final Paciente paciente;
    private final List<Atendimento> atendimentos;

    public HistoricoMedico(Paciente paciente, List<Atendimento> atendimentos) {
        this.paciente = paciente;
        this.atendimentos = atendimentos == null ? List.of() : atendimentos;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    /** Do atendimento mais antigo para o mais recente. */
    public List<Atendimento> getAtendimentosOrdenados() {
        return atendimentos.stream()
                .sorted(Comparator.comparing(Atendimento::getDataReferencia,
                        Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder())))
                .toList();
    }

    /** Todas as consultas do paciente, em qualquer status. */
    public List<Consulta> getConsultas() {
        return porTipo(Consulta.class);
    }

    /** So as consultas ja concluidas. Agendada, cancelada e nao compareceu ficam de fora. */
    public List<Consulta> getConsultasRealizadas() {
        List<Consulta> realizadas = new ArrayList<>();
        for (Consulta consulta : getConsultas()) {
            if (consulta.getStatus() == StatusConsulta.CONCLUIDA) {
                realizadas.add(consulta);
            }
        }
        return List.copyOf(realizadas);
    }

    /** Todas as internacoes, ativas ou com alta. */
    public List<Internacao> getInternacoes() {
        return porTipo(Internacao.class);
    }

    /** Internacoes que ja receberam alta. A ativa continua na linha do tempo e em {@link #getInternacoes()}. */
    public List<Internacao> getInternacoesRealizadas() {
        List<Internacao> realizadas = new ArrayList<>();
        for (Internacao internacao : getInternacoes()) {
            if (!internacao.isAtiva()) {
                realizadas.add(internacao);
            }
        }
        return List.copyOf(realizadas);
    }

    public List<AtendimentoEmergencia> getEmergencias() {
        return porTipo(AtendimentoEmergencia.class);
    }

    public List<ProcedimentoCirurgico> getProcedimentosCirurgicos() {
        return porTipo(ProcedimentoCirurgico.class);
    }

    private <T extends Atendimento> List<T> porTipo(Class<T> tipo) {
        List<T> selecionados = new ArrayList<>();
        for (Atendimento atendimento : getAtendimentosOrdenados()) {
            if (tipo.isInstance(atendimento)) {
                selecionados.add(tipo.cast(atendimento));
            }
        }
        return List.copyOf(selecionados);
    }
}
