package br.pucminas.hospital.busca;

import java.util.Comparator;

import br.pucminas.hospital.model.AtendimentoEmergencia;

/**
 * Ordenacoes da fila do pronto-socorro. A fila recebe o {@link Comparator} em vez de ter a ordem
 * fixa no metodo: PRIORIDADE e o padrao (mais grave primeiro, empate por chegada); CHEGADA atende
 * quem chegou antes, sem olhar a classificacao.
 */
public enum OrdenacaoFilaEmergencia {

    PRIORIDADE(AtendimentoEmergencia.ORDEM_DA_FILA),

    CHEGADA(Comparator.comparing(AtendimentoEmergencia::getDataHoraChegada));

    private final Comparator<AtendimentoEmergencia> comparador;

    OrdenacaoFilaEmergencia(Comparator<AtendimentoEmergencia> comparador) {
        this.comparador = comparador;
    }

    public Comparator<AtendimentoEmergencia> comparador() {
        return comparador;
    }
}
