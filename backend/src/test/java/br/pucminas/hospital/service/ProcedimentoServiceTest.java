package br.pucminas.hospital.service;

import java.util.List;
import br.pucminas.hospital.repository.SalaCirurgicaRepository;
import br.pucminas.hospital.model.SalaCirurgica;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import br.pucminas.hospital.dto.ProcedimentoRequest;
import br.pucminas.hospital.dto.ProcedimentoResponse;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.enums.StatusProcedimento;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;

@ExtendWith(MockitoExtension.class)
class ProcedimentoServiceTest {

    @Mock ProcedimentoCirurgicoRepository procedimentos;
    @Mock PacienteRepository pacientes;
    @Mock ProfissionalSaudeRepository profissionais;
    @Mock DisponibilidadeProfissional disponibilidade;
    @Mock DisponibilidadePaciente disponibilidadePaciente;
    @Mock SalaCirurgicaRepository salas;
    @InjectMocks ProcedimentoService service;

    final LocalDateTime quando = LocalDateTime.of(2026, 6, 1, 9, 0);
    Cirurgiao cirurgiao;
    final SalaCirurgica sala = new SalaCirurgica("Sala 1");

    @BeforeEach
    void preparar() {
        Paciente paciente = new Paciente("Ana");
        ReflectionTestUtils.setField(paciente, "id", 1L);
        cirurgiao = new Cirurgiao("Dr. Bisturi", "CRM-MG 20001", "Geral");
        ReflectionTestUtils.setField(cirurgiao, "id", 2L);
        lenient().when(pacientes.findById(1L)).thenReturn(Optional.of(paciente));
        lenient().when(profissionais.findById(2L)).thenReturn(Optional.of(cirurgiao));
        ReflectionTestUtils.setField(sala, "id", 5L);
        lenient().when(salas.findById(5L)).thenReturn(Optional.of(sala));
        lenient().when(procedimentos.save(any(ProcedimentoCirurgico.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private ProcedimentoRequest pedido() {
        return new ProcedimentoRequest(1L, 2L, "Apendicectomia", "Geral", 5L, "jejum", quando, null);
    }

    @Test
    void agendaQuandoHorarioESalaEstaoLivres() {
        ProcedimentoResponse criado = service.agendar(pedido());
        assertEquals(StatusProcedimento.AGENDADO, criado.status());
        assertEquals("Geral", criado.tipoCirurgia());
        assertEquals("Sala 1", criado.sala());
        assertEquals(ProcedimentoCirurgico.DURACAO_PADRAO_MINUTOS, criado.duracaoMinutos());
        assertEquals("jejum", criado.observacoesPreOperatorias());
        assertEquals(1, cirurgiao.getProcedimentos().size());
        verify(disponibilidade).garantirLivre(2L, quando, ProcedimentoCirurgico.DURACAO_PADRAO_MINUTOS);
        verify(procedimentos).save(any(ProcedimentoCirurgico.class));
    }

    @Test
    void bloqueiaProfissionalOcupadoNoMesmoHorario() {
        doThrow(new RegraNegocioException("Profissional ja possui atendimento neste dia e horario"))
                .when(disponibilidade).garantirLivre(2L, quando, ProcedimentoCirurgico.DURACAO_PADRAO_MINUTOS);
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido()));
        verify(procedimentos, never()).save(any());
    }

    @Test
    void bloqueiaSalaReservadaNoMesmoPeriodo() {
        ProcedimentoCirurgico existente = new ProcedimentoCirurgico(new Paciente("Bia"), cirurgiao, "Colecistectomia",
                "Geral", sala, null, quando.minusMinutes(30), null);
        when(procedimentos.findBySalaId(5L)).thenReturn(List.of(existente));
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido()));
        verify(procedimentos, never()).save(any());
    }
}
