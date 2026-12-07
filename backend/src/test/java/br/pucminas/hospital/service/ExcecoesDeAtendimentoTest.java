package br.pucminas.hospital.service;

import br.pucminas.hospital.repository.SalaCirurgicaRepository;
import br.pucminas.hospital.model.SalaCirurgica;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.GeradorDeCpf;
import br.pucminas.hospital.dto.ConsultaRequest;
import br.pucminas.hospital.dto.EmergenciaRequest;
import br.pucminas.hospital.dto.InternacaoRequest;
import br.pucminas.hospital.dto.ProcedimentoRequest;
import br.pucminas.hospital.dto.ReagendarRequest;
import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.exception.ProfissionalIncompativelException;
import br.pucminas.hospital.exception.QuartoSemVagasException;
import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.Especialidade;
import br.pucminas.hospital.model.enums.Prioridade;
import br.pucminas.hospital.model.enums.TipoConsulta;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.QuartoRepository;

/** Lancamento das tres excecoes nomeadas pelos servicos. A transacao e desfeita no fim de cada teste. */
@SpringBootTest
@Transactional
class ExcecoesDeAtendimentoTest {

    @Autowired ConsultaService consultaService;
    @Autowired ProcedimentoService procedimentoService;
    @Autowired EmergenciaService emergenciaService;
    @Autowired InternacaoService internacaoService;
    @Autowired PacienteRepository pacientes;
    @Autowired ProfissionalSaudeRepository profissionais;
    @Autowired QuartoRepository quartos;
    @Autowired SalaCirurgicaRepository salas;

    final LocalDate dia = LocalDate.of(2043, 1, 10);
    final LocalTime hora = LocalTime.of(9, 0);
    final LocalDateTime instante = LocalDateTime.of(dia, hora);

    Long ana;
    Long bia;
    Long clinico;
    Long outroClinico;
    Long cirurgiao;

    @BeforeEach
    void preparar() {
        ana = novoPaciente("Ana");
        bia = novoPaciente("Bia");
        clinico = profissionais.save(new ClinicoGeral("Dr. A", "CRM-MG 700001")).getId();
        outroClinico = profissionais.save(new ClinicoGeral("Dr. B", "CRM-MG 700002")).getId();
        cirurgiao = profissionais.save(new Cirurgiao("Dr. C", "CRM-MG 700003", "Geral")).getId();
    }

    private Long novoPaciente(String nome) {
        return pacientes.save(new Paciente(nome, GeradorDeCpf.proximo(), LocalDate.of(1990, 1, 1), null, null, null))
                .getId();
    }

    private ConsultaRequest rotina(Long paciente, Long profissional, LocalTime horario) {
        return new ConsultaRequest(TipoConsulta.ROTINA, paciente, profissional, dia, horario, "retorno", null, null);
    }

    private EmergenciaRequest emergencia(Long paciente, Long profissional, LocalDateTime chegada) {
        return new EmergenciaRequest(paciente, profissional, Prioridade.ALTA, "dor", chegada);
    }

    private ProcedimentoRequest procedimento(Long paciente, Long profissional, String sala, LocalDateTime quando) {
        Long salaId = salas.findAll().stream().filter(s -> s.getNome().equals(sala)).findFirst()
                .orElseGet(() -> salas.save(new SalaCirurgica(sala))).getId();
        return new ProcedimentoRequest(paciente, profissional, "Apendicectomia", "Geral", salaId, null, quando, null);
    }

    @Test
    void profissionalOcupadoLancaAtendimentoIndisponivel() {
        consultaService.agendar(rotina(ana, clinico, hora));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(bia, clinico, hora)));
    }

    @Test
    void salaReservadaLancaAtendimentoIndisponivel() {
        Long outroCirurgiao = profissionais.save(new Cirurgiao("Dr. D", "CRM-MG 700004", "Geral")).getId();
        procedimentoService.agendar(procedimento(ana, cirurgiao, "Sala 9", instante));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> procedimentoService.agendar(procedimento(bia, outroCirurgiao, "Sala 9", instante)));
    }

    @Test
    void pacienteNaoTemDoisAtendimentosNoMesmoHorarioMesmoComOutroProfissional() {
        consultaService.agendar(rotina(ana, clinico, hora));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(ana, outroClinico, hora)));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> emergenciaService.registrar(emergencia(ana, outroClinico, instante)));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> procedimentoService.agendar(procedimento(ana, cirurgiao, "Sala 1", instante)));
    }

    @Test
    void consultaCanceladaLiberaOHorarioDoPaciente() {
        Long id = consultaService.agendar(rotina(ana, clinico, hora)).id();
        consultaService.cancelar(id);
        assertDoesNotThrow(() -> consultaService.agendar(rotina(ana, outroClinico, hora)));
    }

    @Test
    void reagendarParaHorarioJaOcupadoDoPacienteEhBloqueado() {
        consultaService.agendar(rotina(ana, clinico, hora));
        Long segunda = consultaService.agendar(rotina(ana, outroClinico, hora.plusHours(1))).id();
        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.reagendar(segunda, new ReagendarRequest(dia, hora)));
    }

    @Test
    void pacienteNaoFicaEmDoisAtendimentosEmAndamento() {
        Long consulta = consultaService.agendar(rotina(ana, clinico, hora)).id();
        consultaService.confirmar(consulta);
        Long naEmergencia = emergenciaService
                .registrar(emergencia(ana, outroClinico, instante.plusHours(2))).id();
        Long cirurgia = procedimentoService
                .agendar(procedimento(ana, cirurgiao, "Sala 1", instante.plusHours(4))).id();
        emergenciaService.iniciar(naEmergencia);

        assertThrows(AtendimentoIndisponivelException.class, () -> consultaService.iniciar(consulta));
        assertThrows(AtendimentoIndisponivelException.class, () -> procedimentoService.iniciar(cirurgia));
    }

    @Test
    void depoisDeConcluirOPacientePodeIniciarOutroAtendimento() {
        Long primeira = emergenciaService.registrar(emergencia(ana, clinico, instante)).id();
        Long segunda = emergenciaService.registrar(emergencia(ana, outroClinico, instante.plusHours(1))).id();
        emergenciaService.iniciar(primeira);
        emergenciaService.concluir(primeira, null);
        assertDoesNotThrow(() -> emergenciaService.iniciar(segunda));
    }

    @Test
    void especialidadeNaoAtendidaLancaProfissionalIncompativel() {
        ConsultaRequest cardiologia = new ConsultaRequest(TipoConsulta.ESPECIALIZADA, ana, clinico, dia, hora,
                "dor no peito", null, Especialidade.CARDIOLOGIA);
        assertThrows(ProfissionalIncompativelException.class, () -> consultaService.agendar(cardiologia));
    }

    @Test
    void procedimentoSemCirurgiaoLancaProfissionalIncompativel() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> procedimentoService.agendar(procedimento(ana, clinico, "Sala 1", instante)));
    }

    @Test
    void quartoLotadoLancaQuartoSemVagas() {
        Long quarto = quartos.save(new Quarto("X-1", 1, 1, TipoQuarto.ENFERMARIA)).getId();
        internacaoService.internar(new InternacaoRequest(ana, clinico, quarto, dia, null, null));
        assertThrows(QuartoSemVagasException.class,
                () -> internacaoService.internar(new InternacaoRequest(bia, clinico, quarto, dia, null, null)));
    }
}
