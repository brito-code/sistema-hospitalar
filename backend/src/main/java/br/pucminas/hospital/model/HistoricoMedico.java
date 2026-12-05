package br.pucminas.hospital.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Organiza os atendimentos ja ligados ao paciente. Nao e tabela: a chave estrangeira
 * continua em {@link Atendimento}.
 */
public class HistoricoMedico {

    private final List<Atendimento> atendimentos;

    public HistoricoMedico(List<Atendimento> atendimentos) {
        this.atendimentos = atendimentos == null ? List.of() : atendimentos;
    }

    /** Do atendimento mais antigo para o mais recente. */
    public List<Atendimento> getAtendimentosOrdenados() {
        return atendimentos.stream()
                .sorted(Comparator.comparing(Atendimento::getDataReferencia,
                        Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder())))
                .toList();
    }

    public List<Consulta> getConsultasRealizadas() {
        return porTipo(Consulta.class);
    }

    public List<Internacao> getInternacoes() {
        return porTipo(Internacao.class);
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
