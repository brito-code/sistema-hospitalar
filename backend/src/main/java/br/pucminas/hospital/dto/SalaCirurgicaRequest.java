package br.pucminas.hospital.dto;

import jakarta.validation.constraints.NotBlank;

public record SalaCirurgicaRequest(@NotBlank String nome) {
}
