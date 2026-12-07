package br.pucminas.hospital.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.enums.StatusProcedimento;

class ProcedimentoCirurgicoTest {

    private final Paciente paciente = new Paciente("Ana");
    private final Cirurgiao cirurgiao = new Cirurgiao("Dr. Bisturi", "CRM-MG 20001", "Cardiaca");
    private final ProfissionalSaude clinico = new ClinicoGeral("Dr. X", "CRM-MG 10001");
    private final LocalDateTime horario = LocalDateTime.of(2026, 6, 1, 9, 0);

    private ProcedimentoCirurgico novo() {
        return new ProcedimentoCirurgico(paciente, cirurgiao, "Apendicectomia", "Geral", new SalaCirurgica("Sala 1"), null, horario, null);
    }

    @Test
    void nasceAgendado() {
        ProcedimentoCirurgico p = novo();
        assertEquals(StatusProcedimento.AGENDADO, p.getStatus());
        assertEquals(horario, p.getDataReferencia());
        assertEquals("Geral", p.getTipoCirurgia());
        assertEquals("Sala 1", p.getSala().getNome());
        assertEquals(List.of(p), cirurgiao.getProcedimentos());
    }

    @Test
    void responsavelPrecisaSerCirurgiao() {
        assertThrows(RegraNegocioException.class,
                () -> new ProcedimentoCirurgico(paciente, clinico, "Apendicectomia", "Geral", new SalaCirurgica("Sala 1"), null, horario, null));
    }

    @Test
    void naoConcluiSemIniciar() {
        ProcedimentoCirurgico p = novo();
        RegraNegocioException erro = assertThrows(RegraNegocioException.class, () -> p.concluir("ok", horario));
        assertTrue(erro.getMessage().contains("iniciado"));
        assertEquals(StatusProcedimento.AGENDADO, p.getStatus());
        assertNull(p.getObservacoes());
    }

    @Test
    void fluxoIniciarEConcluir() {
        ProcedimentoCirurgico p = novo();
        p.iniciar(horario);
        assertEquals(StatusProcedimento.EM_ANDAMENTO, p.getStatus());
        p.concluir("Sem intercorrencias", horario.plusHours(2));
        assertEquals(StatusProcedimento.CONCLUIDO, p.getStatus());
        assertEquals("Sem intercorrencias", p.getObservacoes());
        assertEquals("Sem intercorrencias", p.getObservacoesPosOperatorias());
        assertEquals(horario.plusHours(2), p.getDataHoraFim());
    }

    @Test
    void naoConcluiDuasVezes() {
        ProcedimentoCirurgico p = novo();
        p.iniciar(horario);
        p.concluir(null, horario.plusHours(1));
        assertThrows(RegraNegocioException.class, () -> p.concluir(null, horario.plusHours(2)));
    }

    @Test
    void canceladoNaoPodeSerIniciado() {
        ProcedimentoCirurgico p = novo();
        p.cancelar();
        assertEquals(StatusProcedimento.CANCELADO, p.getStatus());
        assertThrows(RegraNegocioException.class, () -> p.iniciar(horario));
    }

    @Test
    void emAndamentoNaoPodeSerCancelado() {
        ProcedimentoCirurgico p = novo();
        p.iniciar(horario);
        assertThrows(RegraNegocioException.class, p::cancelar);
    }

    @Test
    void transicoesDoEnum() {
        assertFalse(StatusProcedimento.AGENDADO.podeIrPara(StatusProcedimento.CONCLUIDO));
        assertTrue(StatusProcedimento.AGENDADO.podeIrPara(StatusProcedimento.EM_ANDAMENTO));
        assertTrue(StatusProcedimento.EM_ANDAMENTO.podeIrPara(StatusProcedimento.CONCLUIDO));
        assertTrue(StatusProcedimento.CONCLUIDO.isFinal());
        assertTrue(StatusProcedimento.CANCELADO.isFinal());
    }
}
