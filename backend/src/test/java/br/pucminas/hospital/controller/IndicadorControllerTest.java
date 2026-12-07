package br.pucminas.hospital.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.QuartoRepository;

/**
 * O banco de teste e compartilhado com as outras classes, entao os totais globais (modalidade e quartos)
 * sao conferidos pela diferenca antes/depois; os demais usam periodo ou profissional exclusivos deste teste.
 */
@SpringBootTest
@AutoConfigureMockMvc
class IndicadorControllerTest {

    private static final AtomicInteger SEQUENCIA = new AtomicInteger(600000);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PacienteRepository pacienteRepo;
    @Autowired ProfissionalSaudeRepository profissionalRepo;
    @Autowired AtendimentoRepository atendimentoRepo;
    @Autowired QuartoRepository quartoRepo;

    final List<Long> atendimentosCriados = new ArrayList<>();
    final List<Long> quartosCriados = new ArrayList<>();
    long pacienteId;
    long clinicoId;
    long ociosoId;

    @BeforeEach
    void preparar() {
        pacienteId = pacienteRepo.save(new Paciente("Ana")).getId();
        clinicoId = profissionalRepo.save(new ClinicoGeral("Dr. Atende", novoCrm())).getId();
        ociosoId = profissionalRepo.save(new ClinicoGeral("Dr. Ocioso", novoCrm())).getId();
    }

    @AfterEach
    void limpar() {
        atendimentoRepo.deleteAllById(atendimentosCriados);
        quartoRepo.deleteAllById(quartosCriados);
        atendimentosCriados.clear();
        quartosCriados.clear();
    }

    private static String novoCrm() {
        return "CRM-MG " + SEQUENCIA.incrementAndGet();
    }

    private JsonNode ler(MockHttpServletRequestBuilder requisicao) throws Exception {
        String corpo = mvc.perform(requisicao).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        return json.readTree(corpo);
    }

    private long criar(String rota, String corpo, List<Long> destino) throws Exception {
        JsonNode criado = json.readTree(mvc.perform(post(rota).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long id = criado.get("id").asLong();
        destino.add(id);
        return id;
    }

    private long agendar(String data, String horario) throws Exception {
        return criar("/consultas", """
                {"tipo":"ROTINA","pacienteId":%d,"profissionalId":%d,"data":"%s","horario":"%s","motivo":"retorno"}"""
                .formatted(pacienteId, clinicoId, data, horario), atendimentosCriados);
    }

    private void concluir(long consultaId) throws Exception {
        for (String acao : List.of("confirmar", "iniciar", "concluir")) {
            mvc.perform(patch("/consultas/" + consultaId + "/" + acao)).andExpect(status().isOk());
        }
    }

    @Test
    void consultasRealizadasNoPeriodo() throws Exception {
        concluir(agendar("2042-03-01", "09:00"));
        concluir(agendar("2042-03-31", "09:00"));
        concluir(agendar("2042-04-01", "09:00"));
        agendar("2042-03-15", "09:00"); // agendada: nao conta como realizada

        mvc.perform(get("/indicadores/consultas-realizadas").param("inicio", "2042-03-01").param("fim", "2042-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inicio").value("2042-03-01"))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.porTipo.ROTINA").value(2))
                .andExpect(jsonPath("$.porTipo.ESPECIALIZADA").value(0));
    }

    @Test
    void consultasRealizadasExigePeriodoValido() throws Exception {
        mvc.perform(get("/indicadores/consultas-realizadas").param("inicio", "2042-03-01"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/indicadores/consultas-realizadas").param("inicio", "2042-03-31").param("fim", "2042-03-01"))
                .andExpect(status().isConflict());
        mvc.perform(get("/indicadores/consultas-realizadas").param("inicio", "ontem").param("fim", "2042-03-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void atendimentosPorModalidade() throws Exception {
        JsonNode antes = ler(get("/indicadores/atendimentos-por-modalidade"));
        agendar("2042-05-01", "09:00");
        agendar("2042-05-02", "09:00");
        criar("/emergencias", """
                {"pacienteId":%d,"profissionalId":%d,"prioridade":"ALTA","queixaPrincipal":"Dor","dataHoraChegada":"2042-05-03T08:00:00"}"""
                .formatted(pacienteId, clinicoId), atendimentosCriados);

        JsonNode depois = ler(get("/indicadores/atendimentos-por-modalidade"));
        assertEquals(2, depois.get("CONSULTA").asLong() - antes.get("CONSULTA").asLong());
        assertEquals(1, depois.get("EMERGENCIA").asLong() - antes.get("EMERGENCIA").asLong());
        assertTrue(depois.has("INTERNACAO") && depois.has("PROCEDIMENTO_CIRURGICO"));

        JsonNode maio = ler(get("/indicadores/atendimentos-por-modalidade").param("inicio", "2042-05-02")
                .param("fim", "2042-05-31"));
        assertEquals(1, maio.get("CONSULTA").asLong());
        assertEquals(1, maio.get("EMERGENCIA").asLong());
    }

    @Test
    void quartosDisponiveisEOcupados() throws Exception {
        JsonNode antes = ler(get("/indicadores/quartos"));
        long lotado = criar("/quartos", """
                {"numero":"I1","andar":9,"capacidadeMaxima":1,"tipo":"UTI"}""", quartosCriados);
        criar("/quartos", """
                {"numero":"I2","andar":9,"capacidadeMaxima":3,"tipo":"ENFERMARIA"}""", quartosCriados);
        criar("/internacoes", """
                {"pacienteId":%d,"profissionalId":%d,"quartoId":%d,"dataEntrada":"2042-06-01"}"""
                .formatted(pacienteId, clinicoId, lotado), atendimentosCriados);

        JsonNode depois = ler(get("/indicadores/quartos"));
        assertEquals(2, depois.get("total").asLong() - antes.get("total").asLong());
        assertEquals(1, depois.get("disponiveis").asLong() - antes.get("disponiveis").asLong());
        assertEquals(1, depois.get("ocupados").asLong() - antes.get("ocupados").asLong());
        assertEquals(4, depois.get("capacidadeTotal").asInt() - antes.get("capacidadeTotal").asInt());
        assertEquals(1, depois.get("leitosOcupados").asInt() - antes.get("leitosOcupados").asInt());
    }

    @Test
    void atendimentosPorProfissional() throws Exception {
        agendar("2042-07-01", "09:00");
        agendar("2042-07-01", "10:00");
        criar("/emergencias", """
                {"pacienteId":%d,"profissionalId":%d,"prioridade":"BAIXA","queixaPrincipal":"Dor","dataHoraChegada":"2042-08-01T08:00:00"}"""
                .formatted(pacienteId, clinicoId), atendimentosCriados);

        JsonNode ranking = ler(get("/indicadores/atendimentos-por-profissional"));
        assertEquals(3, totalDe(ranking, clinicoId));
        assertEquals(0, totalDe(ranking, ociosoId));
        for (int i = 1; i < ranking.size(); i++) {
            assertTrue(ranking.get(i - 1).get("total").asLong() >= ranking.get(i).get("total").asLong(),
                    "ranking deve vir do maior total para o menor");
        }

        JsonNode julho = ler(get("/indicadores/atendimentos-por-profissional").param("inicio", "2042-07-01")
                .param("fim", "2042-07-31"));
        assertEquals(2, totalDe(julho, clinicoId));
    }

    private static long totalDe(JsonNode ranking, long profissionalId) {
        for (JsonNode linha : ranking) {
            if (linha.get("profissionalId").asLong() == profissionalId) {
                return linha.get("total").asLong();
            }
        }
        return fail("profissional " + profissionalId + " fora do ranking");
    }
}
