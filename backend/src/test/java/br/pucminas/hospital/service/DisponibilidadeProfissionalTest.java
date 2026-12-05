package br.pucminas.hospital.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.repository.AtendimentoEmergenciaRepository;
import br.pucminas.hospital.repository.ConsultaRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;

@ExtendWith(MockitoExtension.class)
class DisponibilidadeProfissionalTest {

    @Mock ConsultaRepository consultas;
    @Mock ProcedimentoCirurgicoRepository procedimentos;
    @Mock AtendimentoEmergenciaRepository emergencias;
    @InjectMocks DisponibilidadeProfissional disponibilidade;

    final LocalDateTime instante = LocalDateTime.of(2026, 10, 6, 8, 0);

    @Test
    void horarioLivreQuandoNenhumaModalidadeOcupa() {
        assertFalse(disponibilidade.ocupado(2L, instante));
    }

    @Test
    void consultaProcedimentoOuEmergenciaOcupamOMesmoHorario() {
        when(consultas.existeConflito(2L, instante.toLocalDate(), instante.toLocalTime())).thenReturn(true);
        assertThrows(RegraNegocioException.class, () -> disponibilidade.garantirLivre(2L, instante));

        when(consultas.existeConflito(2L, instante.toLocalDate(), instante.toLocalTime())).thenReturn(false);
        when(procedimentos.existeConflito(2L, instante)).thenReturn(true);
        assertTrue(disponibilidade.ocupado(2L, instante));

        when(procedimentos.existeConflito(2L, instante)).thenReturn(false);
        when(emergencias.existeConflito(2L, instante)).thenReturn(true);
        assertTrue(disponibilidade.ocupado(2L, instante));
    }
}
