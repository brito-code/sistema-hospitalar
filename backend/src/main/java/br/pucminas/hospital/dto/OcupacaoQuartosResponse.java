package br.pucminas.hospital.dto;

/** Quantidade de quartos por situacao e uso dos leitos. */
public record OcupacaoQuartosResponse(long total, long disponiveis, long ocupados, int capacidadeTotal,
        int leitosOcupados) {
}
