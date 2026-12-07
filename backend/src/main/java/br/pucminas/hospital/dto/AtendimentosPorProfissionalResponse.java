package br.pucminas.hospital.dto;

import br.pucminas.hospital.model.enums.TipoProfissional;

/** Total de atendimentos (todas as modalidades) sob responsabilidade do profissional. */
public record AtendimentosPorProfissionalResponse(Long profissionalId, String nome, TipoProfissional tipo,
        long total) {
}
