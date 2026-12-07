package br.pucminas.hospital.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.pucminas.hospital.model.Atendimento;

/** Acesso polimorfico a todas as modalidades de atendimento, usado pela consulta generica e pelos indicadores. */
public interface AtendimentoRepository extends JpaRepository<Atendimento, Long> {
}
