package br.pucminas.hospital.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.pucminas.hospital.model.enums.Prioridade;
import br.pucminas.hospital.model.enums.StatusConsulta;
import br.pucminas.hospital.model.enums.TipoQuarto;

class HistoricoMedicoTest {

    @Test
    void separaEOrdenaOsAtendimentosDoPaciente() {
        Paciente paciente = new Paciente("Ana");
        ProfissionalSaude profissional = new ClinicoGeral("Dra. Marina", "CRM-MG 10001");
        LocalDate dia = LocalDate.of(2026, 10, 6);

        Consulta consulta = new ConsultaRotina(paciente, profissional, dia, LocalTime.of(8, 0), "retorno", null);
        AtendimentoEmergencia emergencia = new AtendimentoEmergencia(paciente, profissional, Prioridade.ALTA,
                "dor", LocalDateTime.of(2026, 10, 5, 22, 0));

        List<Atendimento> registros = new ArrayList<>();
        registros.add(consulta);
        registros.add(emergencia);

        HistoricoMedico historico = new HistoricoMedico(paciente, registros);

        assertSame(paciente, historico.getPaciente());
        assertEquals(List.of(emergencia, consulta), historico.getAtendimentosOrdenados());
        assertEquals(List.of(consulta), historico.getConsultas());
        assertTrue(historico.getConsultasRealizadas().isEmpty());
        assertEquals(List.of(emergencia), historico.getEmergencias());
        assertTrue(historico.getInternacoes().isEmpty());
        assertTrue(historico.getInternacoesRealizadas().isEmpty());
        assertTrue(historico.getProcedimentosCirurgicos().isEmpty());
    }

    @Test
    void realizadasSoEntramDepoisDeConcluidas() {
        Paciente paciente = new Paciente("Ana");
        ProfissionalSaude profissional = new ClinicoGeral("Dra. Marina", "CRM-MG 10001");
        Consulta consulta = new ConsultaRotina(paciente, profissional, LocalDate.of(2026, 10, 6),
                LocalTime.of(8, 0), "retorno", null);
        consulta.transitarPara(StatusConsulta.CONFIRMADA);
        consulta.iniciarAtendimento();
        consulta.concluir("sem queixas");

        Quarto quarto = new Quarto("101", 1, 2, TipoQuarto.ENFERMARIA);
        Internacao comAlta = new Internacao(paciente, profissional, quarto, LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5));
        comAlta.darAlta(LocalDate.of(2026, 9, 4));
        Internacao ativa = new Internacao(paciente, profissional, quarto, LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 8));

        HistoricoMedico historico = new HistoricoMedico(paciente, List.of(consulta, comAlta, ativa));

        assertEquals(List.of(consulta), historico.getConsultasRealizadas());
        assertEquals(List.of(comAlta), historico.getInternacoesRealizadas());
        assertEquals(List.of(comAlta, ativa), historico.getInternacoes());
        assertEquals(3, historico.getAtendimentosOrdenados().size());
    }

    @Test
    void pacienteExpoeOHistoricoDaPropriaLista() {
        Paciente paciente = new Paciente("Ana");
        assertSame(paciente, paciente.getHistoricoMedico().getPaciente());
        assertTrue(paciente.getHistoricoMedico().getAtendimentosOrdenados().isEmpty());
        assertTrue(paciente.getConsultas().isEmpty());
    }
}
