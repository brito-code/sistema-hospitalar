package br.pucminas.hospital.busca;

import java.time.LocalDateTime;
import java.util.Comparator;

import br.pucminas.hospital.model.Atendimento;

/**
 * Ordenacoes que o cliente pode pedir pelo parametro {@code ordem}. Cada constante guarda o
 * {@link Comparator} que sera repassado a {@link ConsultaGenerica}. Atendimento sem data vai para o fim.
 */
public enum OrdenacaoAtendimento {

    MAIS_ANTIGO(Comparator.comparing(Atendimento::getDataReferencia,
            Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()))),

    MAIS_RECENTE(Comparator.comparing(Atendimento::getDataReferencia,
            Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())));

    private final Comparator<Atendimento> comparador;

    OrdenacaoAtendimento(Comparator<Atendimento> comparador) {
        this.comparador = comparador.thenComparing(Atendimento::getId,
                Comparator.nullsLast(Comparator.<Long>naturalOrder()));
    }

    public Comparator<Atendimento> comparador() {
        return comparador;
    }
}
