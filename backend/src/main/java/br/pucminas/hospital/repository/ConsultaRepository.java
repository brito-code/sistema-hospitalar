package br.pucminas.hospital.repository;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.hospital.model.Consulta;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {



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
