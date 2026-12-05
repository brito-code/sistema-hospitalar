package br.pucminas.hospital.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.pucminas.hospital.model.enums.Prioridade;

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

        HistoricoMedico historico = new HistoricoMedico(registros);

        assertEquals(List.of(emergencia, consulta), historico.getAtendimentosOrdenados());
        assertEquals(List.of(consulta), historico.getConsultasRealizadas());
        assertEquals(List.of(emergencia), historico.getEmergencias());
        assertTrue(historico.getInternacoes().isEmpty());
        assertTrue(historico.getProcedimentosCirurgicos().isEmpty());
    }

    @Test
    void pacienteExpoeOHistoricoDaPropriaLista() {
        Paciente paciente = new Paciente("Ana");
        assertTrue(paciente.getHistoricoMedico().getAtendimentosOrdenados().isEmpty());
        assertTrue(paciente.getConsultas().isEmpty());
    }
}
