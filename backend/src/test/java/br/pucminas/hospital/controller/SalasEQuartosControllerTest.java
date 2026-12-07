package br.pucminas.hospital.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.repository.InternacaoRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.QuartoRepository;

@SpringBootTest
@AutoConfigureMockMvc
class SalasEQuartosControllerTest {

    private static final AtomicInteger SEQ = new AtomicInteger(820000);

    @Autowired MockMvc mvc;
    @Autowired PacienteRepository pacientes;
    @Autowired ProfissionalSaudeRepository profissionais;
    @Autowired QuartoRepository quartos;
    @Autowired InternacaoRepository internacoes;

    private static String json(String nome) {
        return "{\"nome\":\"" + nome + "\"}";
    }

    @Test
    void crudDeSalaCirurgicaComNomeUnico() throws Exception {
        String nome = "Sala CRUD " + SEQ.incrementAndGet();
        String criada = mvc.perform(post("/salas-cirurgicas").contentType(MediaType.APPLICATION_JSON).content(json(nome)))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(criada.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mvc.perform(post("/salas-cirurgicas").contentType(MediaType.APPLICATION_JSON).content(json(nome.toUpperCase())))
                .andExpect(status().isConflict());
        mvc.perform(post("/salas-cirurgicas").contentType(MediaType.APPLICATION_JSON).content(json(" ")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/salas-cirurgicas/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.nome").value(nome));
        mvc.perform(put("/salas-cirurgicas/" + id).contentType(MediaType.APPLICATION_JSON).content(json(nome + " B")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value(nome + " B"));
        mvc.perform(delete("/salas-cirurgicas/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/salas-cirurgicas/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void salaComProcedimentoNaoPodeSerExcluida() throws Exception {
        String sala = mvc.perform(post("/salas-cirurgicas").contentType(MediaType.APPLICATION_JSON)
                .content(json("Sala hist " + SEQ.incrementAndGet()))).andReturn().getResponse().getContentAsString();
        long salaId = Long.parseLong(sala.replaceAll(".*\"id\":(\\d+).*", "$1"));
        long paciente = pacientes.save(new Paciente("Ana")).getId();
        long cirurgiao = profissionais.save(new Cirurgiao("Dr. H", "CRM-MG " + SEQ.incrementAndGet(), "Geral")).getId();

        mvc.perform(post("/procedimentos").contentType(MediaType.APPLICATION_JSON).content("""
                {"pacienteId":%d,"profissionalId":%d,"descricao":"Apendicectomia","tipoCirurgia":"Geral","salaId":%d,
                 "dataHoraAgendada":"2045-02-01T08:00:00","duracaoPrevistaMinutos":90}""".formatted(paciente, cirurgiao, salaId)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.duracaoMinutos").value(90));
        mvc.perform(delete("/salas-cirurgicas/" + salaId)).andExpect(status().isConflict());
        mvc.perform(post("/procedimentos").contentType(MediaType.APPLICATION_JSON).content("""
                {"pacienteId":%d,"profissionalId":%d,"descricao":"X","tipoCirurgia":"Geral","salaId":99999,
                 "dataHoraAgendada":"2045-02-02T08:00:00"}""".formatted(paciente, cirurgiao)))
                .andExpect(status().isNotFound());
    }

    @Test
    void profissionaisDisponiveisPorAreaEHorario() throws Exception {
        String crm = "CRM-MG " + SEQ.incrementAndGet();
        long clinico = profissionais.save(new ClinicoGeral("Dr. Livre", crm)).getId();
        long paciente = pacientes.save(new Paciente("Bia")).getId();
        mvc.perform(post("/consultas").contentType(MediaType.APPLICATION_JSON).content("""
                {"tipo":"ROTINA","pacienteId":%d,"profissionalId":%d,"data":"2046-03-01","horario":"09:00","motivo":"retorno"}"""
                .formatted(paciente, clinico))).andExpect(status().isCreated());

        mvc.perform(get("/profissionais").param("disponivelEm", "2046-03-01T09:10:00"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id==" + clinico + ")]").isEmpty());
        mvc.perform(get("/profissionais").param("disponivelEm", "2046-03-01T09:30:00"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id==" + clinico + ")]").isNotEmpty());
    }

    @Test
    void quartoSoEExcluidoSeNuncaTeveInternacao() throws Exception {
        long vazio = quartos.save(new Quarto("Q-" + SEQ.incrementAndGet(), 1, 2, TipoQuarto.ENFERMARIA)).getId();
        mvc.perform(delete("/quartos/" + vazio)).andExpect(status().isNoContent());
        mvc.perform(delete("/quartos/" + vazio)).andExpect(status().isNotFound());

        Quarto usado = quartos.save(new Quarto("Q-" + SEQ.incrementAndGet(), 1, 2, TipoQuarto.APARTAMENTO));
        Paciente paciente = pacientes.save(new Paciente("Caio"));
        var medico = profissionais.save(new ClinicoGeral("Dr. Q", "CRM-MG " + SEQ.incrementAndGet()));
        Internacao internacao = new Internacao(paciente, medico, usado, LocalDate.of(2046, 1, 1), null);
        internacao.alocarNoQuarto();
        internacoes.save(internacao);

        mvc.perform(delete("/quartos/" + usado.getId())).andExpect(status().isConflict());
    }
}
