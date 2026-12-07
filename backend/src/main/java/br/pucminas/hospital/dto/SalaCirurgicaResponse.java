package br.pucminas.hospital.dto;

import br.pucminas.hospital.model.SalaCirurgica;

public record SalaCirurgicaResponse(Long id, String nome) {

    public static SalaCirurgicaResponse de(SalaCirurgica sala) {
        return new SalaCirurgicaResponse(sala.getId(), sala.getNome());
    }
}
