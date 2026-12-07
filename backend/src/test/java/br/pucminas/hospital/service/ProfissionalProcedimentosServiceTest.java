package br.pucminas.hospital.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import br.pucminas.hospital.dto.ProcedimentoDoCirurgiaoResponse;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.enums.StatusProcedimento;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;

@ExtendWith(MockitoExtension.class)
class ProfissionalProcedimentosServiceTest {

    @Mock ProfissionalSaudeRepository profissionais;
    @Mock PacienteRepository pacientes;
    @Mock ProcedimentoCirurgicoRepository procedimentos;
    @InjectMocks ProfissionalService service;

    @Test
    void listaProcedimentosDoCirurgiaoComPacienteDataEDescricao() {
        Cirurgiao cirurgiao = new Cirurgiao("Dr. Bisturi", "CRM-MG 20001", "Geral");
        ReflectionTestUtils.setField(cirurgiao, "id", 2L);
        Paciente paciente = new Paciente("Ana");
        ReflectionTestUtils.setField(paciente, "id", 1L);
        LocalDateTime quando = LocalDateTime.of(2026, 6, 1, 9, 0);
        ProcedimentoCirurgico p = new ProcedimentoCirurgico(paciente, cirurgiao, "Apendicectomia", "Aberta", quando,
                null);
        when(profissionais.findById(2L)).thenReturn(Optional.of(cirurgiao));
        when(procedimentos.filtrar(2L, null, null)).thenReturn(List.of(p));

        List<ProcedimentoDoCirurgiaoResponse> lista = service.listarProcedimentos(2L);

        assertEquals(1, lista.size());
        assertEquals("Ana", lista.get(0).pacienteNome());
        assertEquals(1L, lista.get(0).pacienteId());
        assertEquals("Apendicectomia", lista.get(0).descricao());
        assertEquals(quando, lista.get(0).dataHoraPrevista());
        assertEquals(StatusProcedimento.AGENDADO, lista.get(0).status());
    }

    @Test
    void cirurgiaoSemProcedimentosDevolveListaVazia() {
        Cirurgiao cirurgiao = new Cirurgiao("Dr. Bisturi", "CRM-MG 20001", "Geral");
        when(profissionais.findById(2L)).thenReturn(Optional.of(cirurgiao));
        when(procedimentos.filtrar(2L, null, null)).thenReturn(List.of());

        assertTrue(service.listarProcedimentos(2L).isEmpty());
    }

    @Test
    void profissionalInexistenteLancaRecursoNaoEncontrado() {
        when(profissionais.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.listarProcedimentos(99L));
    }

    @Test
    void profissionalQueNaoECirurgiaoLancaRegraDeNegocio() {
        when(profissionais.findById(3L)).thenReturn(Optional.of(new ClinicoGeral("Dr. X", "CRM-MG 10001")));

        assertThrows(RegraNegocioException.class, () -> service.listarProcedimentos(3L));
        verifyNoInteractions(procedimentos);
    }
}
