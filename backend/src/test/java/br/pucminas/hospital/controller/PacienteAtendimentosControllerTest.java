package br.pucminas.hospital.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.ConsultaRotina;
import br.pucminas.hospital.model.AtendimentoEmergencia;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProfissionalSaude;
import br.pucminas.hospital.model.enums.Prioridade;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PacienteAtendimentosControllerTest {

    @Autowired MockMvc mvc;
    @Autowired PacienteRepository pacientes;
    @Autowired ProfissionalSaudeRepository profissionais;
    @Autowired AtendimentoRepository atendimentos;
    @PersistenceContext EntityManager em;

    @Test
    void listaSoOsAtendimentosDoPacienteEmOrdemCronologica() throws Exception {
        Paciente ana = pacientes.save(new Paciente("Ana"));
        Paciente bia = pacientes.save(new Paciente("Bia"));
        ProfissionalSaude medico = profissionais.save(new ClinicoGeral("Dr. A", "CRM-MG 710001"));
        // gravados fora de ordem de proposito
        atendimentos.save(new ConsultaRotina(ana, medico, LocalDate.of(2026, 3, 1), LocalTime.of(9, 0), "retorno",
                null));
        atendimentos.save(new AtendimentoEmergencia(ana, medico, Prioridade.ALTA, "dor",
                LocalDateTime.of(2025, 1, 1, 8, 0)));
        atendimentos.save(new ConsultaRotina(bia, medico, LocalDate.of(2026, 3, 2), LocalTime.of(9, 0), "rotina",
                null));
        em.flush();
        em.clear();

        mvc.perform(get("/pacientes/" + ana.getId() + "/atendimentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].modalidade").value("EMERGENCIA"))
                .andExpect(jsonPath("$[1].modalidade").value("CONSULTA"))
                .andExpect(jsonPath("$[1].pacienteId").value(ana.getId()));
    }

    @Test
    void pacienteSemHistoricoDevolveListaVaziaEInexistenteDevolve404() throws Exception {
        Long id = pacientes.save(new Paciente("Caio")).getId();

        mvc.perform(get("/pacientes/" + id + "/atendimentos"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/pacientes/999999/atendimentos")).andExpect(status().isNotFound());
    }
}
