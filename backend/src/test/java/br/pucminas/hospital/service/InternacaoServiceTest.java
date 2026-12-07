package br.pucminas.hospital.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import br.pucminas.hospital.dto.AltaRequest;
import br.pucminas.hospital.dto.InternacaoRequest;
import br.pucminas.hospital.dto.InternacaoResponse;
import br.pucminas.hospital.dto.QuartoRequest;
import br.pucminas.hospital.dto.QuartoResponse;
import br.pucminas.hospital.exception.AltaInvalidaException;
import br.pucminas.hospital.exception.InternacaoAtivaException;
import br.pucminas.hospital.exception.QuartoSemVagasException;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.enums.SituacaoQuarto;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.repository.InternacaoRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.QuartoRepository;

@SpringBootTest
class InternacaoServiceTest {

    @Autowired InternacaoService internacaoService;
    @Autowired QuartoService quartoService;
    @Autowired InternacaoRepository internacaoRepo;
    @Autowired QuartoRepository quartoRepo;
    @Autowired PacienteRepository pacienteRepo;
    @Autowired ProfissionalSaudeRepository profissionalRepo;

    Long pacienteId;
    Long profissionalId;
    final LocalDate entrada = LocalDate.of(2026, 5, 10);
    static final Comparator<Quarto> POR_ID = Comparator.comparing(Quarto::getId);

    @BeforeEach
    void preparar() {
        internacaoRepo.deleteAll();
        quartoRepo.deleteAll();
        pacienteId = pacienteRepo.save(new Paciente("Ana")).getId();
        profissionalId = profissionalRepo.save(new ClinicoGeral("Dr. X", "CRM-MG 10001")).getId();
    }

    private Long novoQuarto(int capacidade) {
        return quartoService.criar(new QuartoRequest("1" + capacidade, 1, capacidade, TipoQuarto.ENFERMARIA)).id();
    }

    private InternacaoResponse internar(Long quartoId) {
        return internar(quartoId, pacienteId);
    }

    private InternacaoResponse internar(Long quartoId, Long paciente) {
        return internacaoService.internar(new InternacaoRequest(paciente, profissionalId, quartoId, entrada, null, null));
    }

    private Long novoPaciente(String nome) {
        return pacienteRepo.save(new Paciente(nome)).getId();
    }

    @Test
    void quartoLotadoRejeitaNovaInternacao() {
        Long quarto = novoQuarto(1);
        internar(quarto);
        assertEquals(SituacaoQuarto.OCUPADO, quartoService.buscar(quarto).situacao());
        Long outro = novoPaciente("Bia");
        assertThrows(QuartoSemVagasException.class, () -> internar(quarto, outro));
    }

    @Test
    void altaLiberaAVagaDoQuarto() {
        Long quarto = novoQuarto(1);
        InternacaoResponse i = internar(quarto);
        InternacaoResponse comAlta = internacaoService.darAlta(i.id(), new AltaRequest(entrada.plusDays(2)));
        assertFalse(comAlta.ativa());
        QuartoResponse q = quartoService.buscar(quarto);
        assertEquals(0, q.ocupacaoAtual());
        assertEquals(SituacaoQuarto.DISPONIVEL, q.situacao());
        internar(quarto); // vaga reaproveitada
    }

    @Test
    void altaDuplicadaEAltaAntesDaEntradaSaoRejeitadas() {
        Long quarto = novoQuarto(2);
        InternacaoResponse i = internar(quarto);
        assertThrows(AltaInvalidaException.class,
                () -> internacaoService.darAlta(i.id(), new AltaRequest(entrada.minusDays(1))));
        internacaoService.darAlta(i.id(), new AltaRequest(entrada));
        assertThrows(AltaInvalidaException.class, () -> internacaoService.darAlta(i.id(), null));
    }

    @Test
    void recursosInexistentesGeramNaoEncontrado() {
        Long quarto = novoQuarto(1);
        assertThrows(RecursoNaoEncontradoException.class, () -> internacaoService.buscar(9999L));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> internacaoService.internar(new InternacaoRequest(9999L, profissionalId, quarto, entrada, null, null)));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> internacaoService.internar(new InternacaoRequest(pacienteId, profissionalId, 9999L, entrada, null, null)));
    }

    @Test
    void naoReduzCapacidadeAbaixoDaOcupacao() {
        Long quarto = novoQuarto(2);
        internar(quarto);
        internar(quarto, novoPaciente("Bia"));
        assertThrows(br.pucminas.hospital.exception.RegraNegocioException.class,
                () -> quartoService.atualizar(quarto, new QuartoRequest("X", 1, 1, TipoQuarto.UTI)));
    }

    @Test
    void filtraQuartosPorSituacao() {
        Long cheio = novoQuarto(1);
        novoQuarto(3);
        internar(cheio);
        assertEquals(1, quartoService.listar(SituacaoQuarto.OCUPADO).size());
        assertEquals(1, quartoService.listar(SituacaoQuarto.DISPONIVEL).size());
        assertEquals(2, quartoService.listar(null).size());
    }

    @Test
    void internarComVagaOcupaAVaga() {
        Long quarto = novoQuarto(2);
        InternacaoResponse i = internar(quarto);
        assertTrue(i.ativa());
        assertEquals(1, quartoService.buscar(quarto).ocupacaoAtual());
    }

    @Test
    void capacidadeMaximaNuncaEhUltrapassada() {
        Long quarto = novoQuarto(2);
        internar(quarto);
        internar(quarto, novoPaciente("Bia"));
        Long terceiro = novoPaciente("Caio");
        assertThrows(QuartoSemVagasException.class, () -> internar(quarto, terceiro));
        assertEquals(2, quartoService.buscar(quarto).ocupacaoAtual());
    }

    @Test
    void altaRegistraADataDeSaida() {
        InternacaoResponse i = internar(novoQuarto(1));
        InternacaoResponse comAlta = internacaoService.darAlta(i.id(), new AltaRequest(entrada.plusDays(3)));
        assertEquals(entrada.plusDays(3), comAlta.dataEfetivaAlta());
    }

    @Test
    void segundaInternacaoAtivaDoMesmoPacienteEhBloqueada() {
        Long q1 = novoQuarto(2);
        Long q2 = novoQuarto(3);
        internar(q1);
        assertThrows(InternacaoAtivaException.class, () -> internar(q2));
        assertEquals(0, quartoService.buscar(q2).ocupacaoAtual());
    }

    @Test
    void novaInternacaoDepoisDaAltaEhPermitida() {
        Long quarto = novoQuarto(1);
        InternacaoResponse i = internar(quarto);
        internacaoService.darAlta(i.id(), new AltaRequest(entrada.plusDays(1)));
        assertTrue(internar(quarto).ativa());
    }

    @Test
    void buscarQuartosPorCriterioRetornaSoOsDisponiveis() {
        Long cheio = novoQuarto(1);
        Long livre = novoQuarto(3);
        internar(cheio);
        List<QuartoResponse> disponiveis = quartoService.buscar(Quarto.DISPONIVEL, POR_ID);
        assertEquals(List.of(livre), disponiveis.stream().map(QuartoResponse::id).toList());
        assertEquals(SituacaoQuarto.DISPONIVEL, disponiveis.get(0).situacao());
    }

    @Test
    void buscarInternacoesPorCriterioRetornaOHistoricoDoPaciente() {
        Long q1 = novoQuarto(1);
        Long q2 = novoQuarto(1);
        InternacaoResponse primeira = internar(q1);
        internacaoService.darAlta(primeira.id(), new AltaRequest(entrada.plusDays(2)));
        InternacaoResponse segunda = internacaoService.internar(
                new InternacaoRequest(pacienteId, profissionalId, q2, entrada.plusDays(5), null, null));
        internar(novoQuarto(1), novoPaciente("Bia")); // de outro paciente: fica fora do historico

        List<InternacaoResponse> historico = internacaoService.listar(pacienteId);
        assertEquals(List.of(primeira.id(), segunda.id()), historico.stream().map(InternacaoResponse::id).toList());
        assertEquals(entrada.plusDays(2), historico.get(0).dataEfetivaAlta());
        assertEquals(q1, historico.get(0).quartoId());
        assertNull(historico.get(1).dataEfetivaAlta());
        assertEquals(q2, historico.get(1).quartoId());
        assertThrows(RecursoNaoEncontradoException.class, () -> internacaoService.listar(9999L));
    }

    @Test
    void operacoesPorCriterioNaoTemFiltroFixo() {
        Long q1 = novoQuarto(1);
        Long q2 = novoQuarto(2);
        InternacaoResponse ativa = internar(q1);
        InternacaoResponse encerrada = internar(q2, novoPaciente("Bia"));
        internacaoService.darAlta(encerrada.id(), new AltaRequest(entrada));

        assertEquals(2, quartoService.buscar(q -> true, POR_ID).size());
        assertEquals(0, quartoService.buscar(q -> false, POR_ID).size());
        assertEquals(1, quartoService.buscar(q -> q.getCapacidadeMaxima() == 2, POR_ID).size());

        assertEquals(2, internacaoService.buscarInternacoes(i -> true).size());
        assertEquals(List.of(ativa.id()),
                internacaoService.buscarInternacoes(Internacao.ATIVA).stream().map(Internacao::getId).toList());
        List<Internacao> doQuarto2 = internacaoService.buscarInternacoes(i -> i.getQuarto().getId().equals(q2));
        // fora de transacao: quarto e paciente da entidade devolvida precisam estar acessiveis
        assertEquals(q2, doQuarto2.get(0).getQuarto().getId());
        assertEquals("Bia", doQuarto2.get(0).getPaciente().getNome());
    }
}
