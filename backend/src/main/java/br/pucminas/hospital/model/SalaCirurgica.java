package br.pucminas.hospital.model;

import br.pucminas.hospital.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Recurso fisico reservado por cada procedimento cirurgico: duas cirurgias nao dividem a sala no mesmo periodo. */
@Entity
public class SalaCirurgica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nome;

    protected SalaCirurgica() {
    }

    public SalaCirurgica(String nome) {
        renomear(nome);
    }

    public void renomear(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new RegraNegocioException("Nome da sala cirurgica e obrigatorio");
        }
        this.nome = nome.trim();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
}
