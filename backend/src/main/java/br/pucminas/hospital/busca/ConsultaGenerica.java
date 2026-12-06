package br.pucminas.hospital.busca;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Consulta generica do sistema: recebe a colecao, o criterio de selecao ({@link Predicate}) e a
 * ordenacao ({@link Comparator}). As listagens (atendimentos do paciente, consultas por profissional,
 * atendimentos por situacao, quartos disponiveis e fila de emergencia) usam este mesmo metodo e
 * mudam apenas o criterio e a ordenacao que passam.
 */
public final class ConsultaGenerica {

    private ConsultaGenerica() {
    }

    /**
     * Seleciona os itens que atendem ao criterio e os devolve na ordem pedida.
     *
     * @param itens     colecao de origem; nao e alterada
     * @param criterio  condicao de selecao; {@code null} seleciona todos
     * @param ordenacao ordem do resultado; {@code null} mantem a ordem da colecao
     * @return lista imutavel com os itens selecionados
     */
    public static <T> List<T> buscar(Collection<? extends T> itens, Predicate<? super T> criterio,
            Comparator<? super T> ordenacao) {
        Objects.requireNonNull(itens, "itens");
        Stream<T> fluxo = new ArrayList<T>(itens).stream();
        if (criterio != null) {
            fluxo = fluxo.filter(criterio);
        }
        if (ordenacao != null) {
            fluxo = fluxo.sorted(ordenacao);
        }
        return fluxo.toList();
    }
}
