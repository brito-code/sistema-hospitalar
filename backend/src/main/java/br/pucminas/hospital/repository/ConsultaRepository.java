package br.pucminas.hospital.repository;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.hospital.model.Consulta;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    /** Horario ocupado por atendimento que nao foi cancelado. */
    @Query("""
            select case when count(c) > 0 then true else false end
            from Consulta c
            where c.profissionalResponsavel.id = :profissionalId
              and c.data = :data
              and c.horario = :horario
              and c.status <> br.pucminas.hospital.model.enums.StatusConsulta.CANCELADA
            """)
    boolean existeConflito(@Param("profissionalId") Long profissionalId, @Param("data") LocalDate data,
            @Param("horario") LocalTime horario);

    /** Mesmo criterio de {@link #existeConflito}, agora pelo paciente. */
    @Query("""
            select case when count(c) > 0 then true else false end
            from Consulta c
            where c.paciente.id = :pacienteId
              and c.data = :data
              and c.horario = :horario
              and c.status <> br.pucminas.hospital.model.enums.StatusConsulta.CANCELADA
            """)
    boolean existeConflitoDoPaciente(@Param("pacienteId") Long pacienteId, @Param("data") LocalDate data,
            @Param("horario") LocalTime horario);

    @Query("""
            select case when count(a) > 0 then true else false end
            from Consulta a
            where a.paciente.id = :pacienteId
              and a.id <> :atendimentoId
              and a.status = br.pucminas.hospital.model.enums.StatusConsulta.EM_ATENDIMENTO
            """)
    boolean existeEmAndamentoDoPaciente(@Param("pacienteId") Long pacienteId,
            @Param("atendimentoId") Long atendimentoId);
}
