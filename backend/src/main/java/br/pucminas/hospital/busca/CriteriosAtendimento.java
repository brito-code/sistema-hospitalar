package br.pucminas.hospital.busca;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Predicate;

import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.enums.Modalidade;

/**
 * Criterios prontos para a {@link ConsultaGenerica}. Cada metodo devolve um {@link Predicate} que pode
 * ser combinado com {@code and}/{@code or}. Parametro nulo significa "sem filtro": o criterio aceita tudo.
 * Os metodos sao genericos para servir tanto a lista de Atendimento quanto a de uma subclasse (Consulta...).
 */
public final class CriteriosAtendimento {

    private CriteriosAtendimento() {
    }

    public static <T extends Atendimento> Predicate<T> todos() {
        return atendimento -> true;
    }

    public static <T extends Atendimento> Predicate<T> doPaciente(Long pacienteId) {
        if (pacienteId == null) {
            return todos();
        }
        return atendimento -> atendimento.getPaciente() != null
                && pacienteId.equals(atendimento.getPaciente().getId());
    }

    public static <T extends Atendimento> Predicate<T> doProfissional(Long profissionalId) {
        if (profissionalId == null) {
            return todos();
        }
        return atendimento -> atendimento.getProfissionalResponsavel() != null
                && profissionalId.equals(atendimento.getProfissionalResponsavel().getId());
    }

    /** Situacao comparada sem diferenciar maiusculas (AGENDADA, EM_ATENDIMENTO, ATIVA, ALTA...). */
    public static <T extends Atendimento> Predicate<T> naSituacao(String situacao) {
        if (situacao == null || situacao.isBlank()) {
            return todos();
        }
        String procurada = situacao.trim();
        return atendimento -> procurada.equalsIgnoreCase(atendimento.getSituacao());
    }

    public static <T extends Atendimento> Predicate<T> daModalidade(Modalidade modalidade) {
        if (modalidade == null) {
            return todos();
        }
        return atendimento -> atendimento.getModalidade() == modalidade;
    }

    /** Data de referencia do atendimento entre {@code inicio} e {@code fim}, inclusive. Limite nulo fica aberto. */
    public static <T extends Atendimento> Predicate<T> noPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null && fim == null) {
            return todos();
        }
        return atendimento -> {
            LocalDateTime referencia = atendimento.getDataReferencia();
            if (referencia == null) {
                return false;
            }
            LocalDate dia = referencia.toLocalDate();
            return (inicio == null || !dia.isBefore(inicio)) && (fim == null || !dia.isAfter(fim));
        };
    }
}
