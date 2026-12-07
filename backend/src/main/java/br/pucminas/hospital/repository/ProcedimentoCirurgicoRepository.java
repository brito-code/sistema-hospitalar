package br.pucminas.hospital.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.enums.StatusProcedimento;

public interface ProcedimentoCirurgicoRepository extends JpaRepository<ProcedimentoCirurgico, Long> {

    List<ProcedimentoCirurgico> findBySalaId(Long salaId);

    boolean existsBySalaId(Long salaId);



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
            select case when count(a) > 0 then true else false end
            from ProcedimentoCirurgico a
            where a.paciente.id = :pacienteId
              and a.id <> :atendimentoId
              and a.status = br.pucminas.hospital.model.enums.StatusProcedimento.EM_ANDAMENTO
            """)
    boolean existeEmAndamentoDoPaciente(@Param("pacienteId") Long pacienteId,
            @Param("atendimentoId") Long atendimentoId);
}
