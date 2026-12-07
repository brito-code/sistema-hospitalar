package br.pucminas.hospital.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.enums.StatusProcedimento;

public interface ProcedimentoCirurgicoRepository extends JpaRepository<ProcedimentoCirurgico, Long> {

    /** Horario ocupado por procedimento que nao foi cancelado. */
    @Query("""
            select case when count(p) > 0 then true else false end
            from ProcedimentoCirurgico p
            where p.profissionalResponsavel.id = :profissionalId
              and p.dataHoraAgendada = :dataHora
              and p.status <> br.pucminas.hospital.model.enums.StatusProcedimento.CANCELADO
            """)
    boolean existeConflito(@Param("profissionalId") Long profissionalId, @Param("dataHora") LocalDateTime dataHora);

    /**
     * Sala reservada no periodo: outro procedimento nao cancelado no mesmo horario,
     * ou ainda em curso quando a hora pedida cai entre o inicio e o fim.
     */
    @Query("""
            select case when count(p) > 0 then true else false end
            from ProcedimentoCirurgico p
            where lower(p.sala) = lower(:sala)
              and p.status <> br.pucminas.hospital.model.enums.StatusProcedimento.CANCELADO
              and (p.dataHoraAgendada = :inicio
                or (p.dataHoraFim is not null and p.dataHoraAgendada < :inicio and p.dataHoraFim > :inicio))
            """)
    boolean salaOcupada(@Param("sala") String sala, @Param("inicio") LocalDateTime inicio);

    @Query("""
            select p from ProcedimentoCirurgico p
            where (:profissionalId is null or p.profissionalResponsavel.id = :profissionalId)
              and (:pacienteId is null or p.paciente.id = :pacienteId)
              and (:status is null or p.status = :status)
            order by p.dataHoraAgendada
            """)
    List<ProcedimentoCirurgico> filtrar(@Param("profissionalId") Long profissionalId,
            @Param("pacienteId") Long pacienteId, @Param("status") StatusProcedimento status);

    @Query("""
            select case when count(p) > 0 then true else false end
            from ProcedimentoCirurgico p
            where p.paciente.id = :pacienteId
              and p.dataHoraAgendada = :dataHora
              and p.status <> br.pucminas.hospital.model.enums.StatusProcedimento.CANCELADO
            """)
    boolean existeConflitoDoPaciente(@Param("pacienteId") Long pacienteId,
            @Param("dataHora") LocalDateTime dataHora);

    @Query("""
            select case when count(a) > 0 then true else false end
            from ProcedimentoCirurgico a
            where a.paciente.id = :pacienteId
              and a.id <> :atendimentoId
              and a.status = br.pucminas.hospital.model.enums.StatusProcedimento.EM_ANDAMENTO
            """)
    boolean existeEmAndamentoDoPaciente(@Param("pacienteId") Long pacienteId,
            @Param("atendimentoId") Long atendimentoId);
}
