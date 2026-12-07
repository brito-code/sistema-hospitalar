package br.pucminas.hospital.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.busca.ConsultaGenerica;
import br.pucminas.hospital.busca.CriteriosAtendimento;
import br.pucminas.hospital.dto.AtendimentosPorProfissionalResponse;
import br.pucminas.hospital.dto.ConsultasRealizadasResponse;
import br.pucminas.hospital.dto.OcupacaoQuartosResponse;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.Consulta;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.Modalidade;
import br.pucminas.hospital.model.enums.SituacaoQuarto;
import br.pucminas.hospital.model.enums.StatusConsulta;
import br.pucminas.hospital.model.enums.TipoConsulta;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.repository.ConsultaRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.QuartoRepository;

/**
 * Indicadores do painel. Seleciona os registros com a {@link ConsultaGenerica} e agrupa com
 * {@link Collectors#groupingBy}, recebendo como {@link Function} a chave de cada agrupamento.
 */
@Service
@Transactional(readOnly = true)
public class IndicadorService {

    private final AtendimentoRepository atendimentos;
    private final ConsultaRepository consultas;
    private final QuartoRepository quartos;
    private final ProfissionalSaudeRepository profissionais;

    public IndicadorService(AtendimentoRepository atendimentos, ConsultaRepository consultas,
            QuartoRepository quartos, ProfissionalSaudeRepository profissionais) {
        this.atendimentos = atendimentos;
        this.consultas = consultas;
        this.quartos = quartos;
        this.profissionais = profissionais;
    }

    /** Consultas CONCLUIDAS com data entre {@code inicio} e {@code fim}, inclusive. */
    public ConsultasRealizadasResponse consultasRealizadas(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        Predicate<Consulta> criterio = CriteriosAtendimento.<Consulta>noPeriodo(inicio, fim)
                .and(consulta -> consulta.getStatus() == StatusConsulta.CONCLUIDA);
        List<Consulta> realizadas = ConsultaGenerica.buscar(consultas.findAll(), criterio, null);
        Map<TipoConsulta, Long> porTipo = contarPorEnum(realizadas, Consulta::getTipo, TipoConsulta.class);
        return new ConsultasRealizadasResponse(inicio, fim, realizadas.size(), porTipo);
    }

    /** Quantidade de atendimentos de cada modalidade; o periodo e opcional. Modalidade sem registro aparece com 0. */
    public Map<Modalidade, Long> atendimentosPorModalidade(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        List<Atendimento> selecionados = ConsultaGenerica.buscar(atendimentos.findAll(),
                CriteriosAtendimento.noPeriodo(inicio, fim), null);
        return contarPorEnum(selecionados, Atendimento::getModalidade, Modalidade.class);
    }

    public OcupacaoQuartosResponse ocupacaoQuartos() {
        List<Quarto> todos = quartos.findAll();
        Map<SituacaoQuarto, Long> porSituacao = contarPorEnum(todos, Quarto::getSituacao, SituacaoQuarto.class);
        int capacidade = todos.stream().mapToInt(Quarto::getCapacidadeMaxima).sum();
        int leitosOcupados = todos.stream().mapToInt(Quarto::getOcupacaoAtual).sum();
        return new OcupacaoQuartosResponse(todos.size(), porSituacao.get(SituacaoQuarto.DISPONIVEL),
                porSituacao.get(SituacaoQuarto.OCUPADO), capacidade, leitosOcupados);
    }

    /**
     * Atendimentos por profissional responsavel, do que mais atendeu para o que menos atendeu (empate pelo
     * nome). Profissional sem atendimento no periodo aparece com total 0.
     */
    public List<AtendimentosPorProfissionalResponse> atendimentosPorProfissional(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        Map<Long, Long> totalPorProfissional = ConsultaGenerica
                .buscar(atendimentos.findAll(), CriteriosAtendimento.noPeriodo(inicio, fim), null).stream()
                .collect(Collectors.groupingBy(a -> a.getProfissionalResponsavel().getId(), Collectors.counting()));

        return profissionais.findAll().stream()
                .map(p -> new AtendimentosPorProfissionalResponse(p.getId(), p.getNome(), p.getTipo(),
                        totalPorProfissional.getOrDefault(p.getId(), 0L)))
                .sorted(Comparator.comparingLong(AtendimentosPorProfissionalResponse::total).reversed()
                        .thenComparing(AtendimentosPorProfissionalResponse::nome,
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    /** Conta os itens pela chave enum que a funcao extrai; toda constante do enum aparece, mesmo com 0. */
    private static <T, E extends Enum<E>> Map<E, Long> contarPorEnum(List<T> itens, Function<? super T, E> chave,
            Class<E> tipo) {
        Map<E, Long> contagem = new EnumMap<>(tipo);
        for (E constante : tipo.getEnumConstants()) {
            contagem.put(constante, 0L);
        }
        contagem.putAll(itens.stream().collect(Collectors.groupingBy(chave, Collectors.counting())));
        return contagem;
    }

    private static void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RegraNegocioException("Periodo invalido: a data final e anterior a data inicial");
        }
    }
}
