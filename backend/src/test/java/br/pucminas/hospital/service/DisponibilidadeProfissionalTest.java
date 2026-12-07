package br.pucminas.hospital.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.ConsultaRotina;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.SalaCirurgica;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.model.enums.StatusConsulta;

@ExtendWith(MockitoExtension.class)
class DisponibilidadeProfissionalTest {

    @Mock AtendimentoRepository atendimentos;
    @InjectMocks DisponibilidadeProfissional disponibilidade;

    final LocalDateTime inicio = LocalDateTime.of(2026, 10, 6, 8, 0);
    final ClinicoGeral clinico = new ClinicoGeral("Dr. A", "CRM-MG 1");
    final Paciente paciente = new Paciente("Ana");

    private ConsultaRotina consultaAs(LocalTime horario) {
        return new ConsultaRotina(paciente, clinico, LocalDate.of(2026, 10, 6), horario, "retorno", null);
    }

    @Test
    void agendaVaziaDeixaOHorarioLivre() {
        assertFalse(disponibilidade.ocupado(2L, inicio, 30));
    }

    @Test
    void consultaQueComecaDentroDoPeriodoDeOutraConflita() {
        when(atendimentos.findByProfissionalResponsavelId(2L)).thenReturn(List.of(consultaAs(LocalTime.of(8, 0))));

        // 08:15 cai no meio da consulta das 08:00 (08:00-08:30)
        assertTrue(disponibilidade.ocupado(2L, inicio.plusMinutes(15), 30));
        // 07:45 + 30 min termina as 08:15, depois do inicio da consulta existente
        assertTrue(disponibilidade.ocupado(2L, inicio.minusMinutes(15), 30));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> disponibilidade.garantirLivre(2L, inicio.plusMinutes(15), 30));
    }

    @Test
    void periodosApenasEncostadosNaoConflitam() {
        when(atendimentos.findByProfissionalResponsavelId(2L)).thenReturn(List.of(consultaAs(LocalTime.of(8, 0))));

        assertFalse(disponibilidade.ocupado(2L, inicio.plusMinutes(30), 30));
        assertFalse(disponibilidade.ocupado(2L, inicio.minusMinutes(30), 30));
    }

    @Test
    void consultaCanceladaLiberaOPeriodo() {
        ConsultaRotina cancelada = consultaAs(LocalTime.of(8, 0));
        cancelada.transitarPara(StatusConsulta.CANCELADA);
        when(atendimentos.findByProfissionalResponsavelId(2L)).thenReturn(List.of(cancelada));

        assertFalse(disponibilidade.ocupado(2L, inicio, 30));
    }

    @Test
    void cirurgiaLongaBloqueiaConsultaDuranteToda_aDuracao() {
        Cirurgiao cirurgiao = new Cirurgiao("Dr. C", "CRM-MG 3", "Geral");
        ProcedimentoCirurgico cirurgia = new ProcedimentoCirurgico(paciente, cirurgiao, "Apendicectomia", "Geral",
                new SalaCirurgica("Sala 1"), null, inicio, 180);
        when(atendimentos.findByProfissionalResponsavelId(3L)).thenReturn(List.of(cirurgia));

        assertTrue(disponibilidade.ocupado(3L, inicio.plusHours(2), 30));
        assertFalse(disponibilidade.ocupado(3L, inicio.plusHours(3), 30));
    }
}
