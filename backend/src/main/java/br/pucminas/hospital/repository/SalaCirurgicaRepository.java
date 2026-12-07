package br.pucminas.hospital.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.pucminas.hospital.model.SalaCirurgica;

public interface SalaCirurgicaRepository extends JpaRepository<SalaCirurgica, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    List<SalaCirurgica> findAllByOrderByNome();
}
