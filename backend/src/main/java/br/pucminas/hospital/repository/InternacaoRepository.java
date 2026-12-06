package br.pucminas.hospital.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.pucminas.hospital.model.Internacao;

public interface InternacaoRepository extends JpaRepository<Internacao, Long> {

    /** Internacao ativa = sem data efetiva de alta. */
    boolean existsByPacienteIdAndDataEfetivaAltaIsNull(Long pacienteId);

    /** Traz quarto e paciente junto, para a entidade devolvida continuar legivel fora da transacao. */
    @Query("select i from Internacao i join fetch i.quarto join fetch i.paciente")
    List<Internacao> findAllComQuartoEPaciente();
}
