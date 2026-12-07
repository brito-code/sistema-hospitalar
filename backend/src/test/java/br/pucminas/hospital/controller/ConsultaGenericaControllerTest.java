package br.pucminas.hospital.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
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

import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.QuartoRepository;

/** Listagens que passam pela consulta generica: cada uma muda so o criterio e a ordenacao. */
@SpringBootTest
@AutoConfigureMockMvc
class ConsultaGenericaControllerTest {

    /** Registros unicos: o banco de teste e compartilhado com as outras classes. */
    private static final AtomicInteger SEQUENCIA = new AtomicInteger(500000);

    @Autowired MockMvc mvc;
    @Autowired PacienteRepository pacienteRepo;
    @Autowired ProfissionalSaudeRepository profissionalRepo;
    @Autowired AtendimentoRepository atendimentoRepo;
    @Autowired QuartoRepository quartoRepo;

    final List<Long> atendimentosCriados = new ArrayList<>();
    final List<Long> quartosCriados = new ArrayList<>();
    long anaId;
    long beatrizId;
    long clinicoId;
    long outroClinicoId;

    @BeforeEach
    void preparar() {
        anaId = pacienteRepo.save(new Paciente("Ana")).getId();
        beatrizId = pacienteRepo.save(new Paciente("Beatriz")).getId();
        clinicoId = profissionalRepo.save(new ClinicoGeral("Dr. Geral", novoCrm())).getId();
        outroClinicoId = profissionalRepo.save(new ClinicoGeral("Dra. Outra", novoCrm())).getId();
    }

    /** Remove so o que foi criado aqui; internacoes antes dos quartos por causa da chave estrangeira. */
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

    private static long id(String json) {
        return Long.parseLong(json.replaceAll(".*?\"id\":(\\d+).*", "$1"));
    }

    private long criar(String rota, String corpo) throws Exception {
        String resp = mvc.perform(post(rota).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = id(resp);
        if (rota.equals("/quartos")) {
            quartosCriados.add(id);
        } else {
            atendimentosCriados.add(id);
        }
        return id;
    }

    private long agendar(long pacienteId, long profissionalId, String data, String horario) throws Exception {
        return criar("/consultas", """
                {"tipo":"ROTINA","pacienteId":%d,"profissionalId":%d,"data":"%s","horario":"%s","motivo":"retorno"}"""
                .formatted(pacienteId, profissionalId, data, horario));
    }

    private long registrarEmergencia(long pacienteId, String prioridade, String chegada) throws Exception {
        return criar("/emergencias", """
                {"pacienteId":%d,"profissionalId":%d,"prioridade":"%s","queixaPrincipal":"Dor","dataHoraChegada":"%s"}"""
                .formatted(pacienteId, outroClinicoId, prioridade, chegada));
    }

    private long criarQuarto(int andar) throws Exception {
        return criar("/quartos", """
                {"numero":"Q%d","andar":%d,"capacidadeMaxima":1,"tipo":"ENFERMARIA"}"""
                .formatted(SEQUENCIA.incrementAndGet(), andar));
    }

    @Test
    void atendimentosDeUmPacienteDeTodasAsModalidades() throws Exception {
        long consultaMarco = agendar(anaId, clinicoId, "2041-03-10", "09:00");
        long consultaJaneiro = agendar(anaId, clinicoId, "2041-01-10", "09:00");
        long emergencia = registrarEmergencia(anaId, "ALTA", "2041-02-10T08:00:00");
        agendar(beatrizId, clinicoId, "2041-01-05", "09:00");

        mvc.perform(get("/atendimentos").param("pacienteId", String.valueOf(anaId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(consultaJaneiro))
                .andExpect(jsonPath("$[0].modalidade").value("CONSULTA"))
                .andExpect(jsonPath("$[1].id").value(emergencia))
                .andExpect(jsonPath("$[1].modalidade").value("EMERGENCIA"))
                .andExpect(jsonPath("$[2].id").value(consultaMarco));

        mvc.perform(get("/atendimentos").param("pacienteId", String.valueOf(anaId)).param("ordem", "MAIS_RECENTE"))
                .andExpect(jsonPath("$[0].id").value(consultaMarco))
                .andExpect(jsonPath("$[2].id").value(consultaJaneiro));

        mvc.perform(get("/atendimentos").param("pacienteId", String.valueOf(anaId)).param("modalidade", "EMERGENCIA"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].situacao").value("AGUARDANDO_AVALIACAO"));
    }

    @Test
    void consultasPorProfissional() throws Exception {
        long segunda = agendar(anaId, clinicoId, "2041-04-02", "10:00");
        long primeira = agendar(beatrizId, clinicoId, "2041-04-01", "10:00");
        agendar(anaId, outroClinicoId, "2041-04-01", "10:00");

        mvc.perform(get("/consultas").param("profissionalId", String.valueOf(clinicoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(primeira))
                .andExpect(jsonPath("$[1].id").value(segunda));

        mvc.perform(get("/consultas").param("profissionalId", String.valueOf(clinicoId))
                .param("pacienteId", String.valueOf(anaId)).param("ordem", "MAIS_RECENTE"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(segunda));
    }

    @Test
    void atendimentosPorSituacao() throws Exception {
        long confirmada = agendar(anaId, clinicoId, "2041-05-01", "09:00");
        long agendada = agendar(beatrizId, clinicoId, "2041-05-02", "09:00");
        mvc.perform(patch("/consultas/" + confirmada + "/confirmar")).andExpect(status().isOk());

        mvc.perform(get("/atendimentos").param("profissionalId", String.valueOf(clinicoId))
                .param("situacao", "confirmada"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(confirmada))
                .andExpect(jsonPath("$[0].situacao").value("CONFIRMADA"));

        mvc.perform(get("/atendimentos").param("situacao", "AGENDADA"))
                .andExpect(jsonPath("$[*].id", hasItem((int) agendada)))
                .andExpect(jsonPath("$[*].id", not(hasItem((int) confirmada))));
    }

    @Test
    void quartosDisponiveis() throws Exception {
        long livre = criarQuarto(97);
        long lotado = criarQuarto(98);
        criar("/internacoes", """
                {"pacienteId":%d,"profissionalId":%d,"quartoId":%d,"dataEntrada":"2041-06-01"}"""
                .formatted(anaId, clinicoId, lotado));

        mvc.perform(get("/quartos").param("situacao", "DISPONIVEL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) livre)))
                .andExpect(jsonPath("$[*].id", not(hasItem((int) lotado))));
        mvc.perform(get("/quartos").param("situacao", "OCUPADO"))
                .andExpect(jsonPath("$[*].id", hasItem((int) lotado)));

        mvc.perform(get("/atendimentos").param("pacienteId", String.valueOf(anaId)).param("situacao", "ATIVA"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].modalidade").value("INTERNACAO"));
    }

    @Test
    void filaDeEmergenciaRecebeAOrdenacao() throws Exception {
        long baixaCedo = registrarEmergencia(anaId, "BAIXA", "2041-07-01T07:00:00");
        long criticaTarde = registrarEmergencia(beatrizId, "CRITICA", "2041-07-01T09:00:00");

        mvc.perform(get("/emergencias/aguardando"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(criticaTarde))
                .andExpect(jsonPath("$[1].id").value(baixaCedo));
        mvc.perform(get("/emergencias/aguardando").param("ordem", "CHEGADA"))
                .andExpect(jsonPath("$[0].id").value(baixaCedo))
                .andExpect(jsonPath("$[1].id").value(criticaTarde));
        mvc.perform(get("/emergencias/aguardando").param("ordem", "INVALIDA"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ordemInvalidaRetorna400() throws Exception {
        mvc.perform(get("/atendimentos").param("ordem", "QUALQUER")).andExpect(status().isBadRequest());
        mvc.perform(get("/atendimentos").param("modalidade", "QUALQUER")).andExpect(status().isBadRequest());
        mvc.perform(get("/consultas").param("ordem", "QUALQUER")).andExpect(status().isBadRequest());
    }
}
