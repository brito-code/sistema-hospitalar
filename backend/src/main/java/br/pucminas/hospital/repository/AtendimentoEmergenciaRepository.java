package br.pucminas.hospital.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.hospital.model.AtendimentoEmergencia;

public interface AtendimentoEmergenciaRepository extends JpaRepository<AtendimentoEmergencia, Long> {

    /** Emergencia ainda nao concluida ocupa o horario de chegada do profissional. */
    @Query("""
            select case when count(e) > 0 then true else false end
            from AtendimentoEmergencia e
            where e.profissionalResponsavel.id = :profissionalId
              and e.dataHoraChegada = :dataHora
              and e.status <> br.pucminas.hospital.model.enums.StatusEmergencia.CONCLUIDO
            """)
    boolean existeConflito(@Param("profissionalId") Long profissionalId, @Param("dataHora") LocalDateTime dataHora);
}
