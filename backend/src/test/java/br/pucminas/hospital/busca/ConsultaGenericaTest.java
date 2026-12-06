package br.pucminas.hospital.busca;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.AtendimentoEmergencia;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.ConsultaRotina;
import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProfissionalSaude;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.Modalidade;
import br.pucminas.hospital.model.enums.Prioridade;
import br.pucminas.hospital.model.enums.TipoQuarto;

class ConsultaGenericaTest {

    private final Paciente paciente = new Paciente("Ana");
    private final ProfissionalSaude clinico = new ClinicoGeral("Dr. X", "CRM-MG 1");

    @Test
    void filtraPeloCriterioEOrdenaPeloComparator() {
        List<String> nomes = List.of("Carla", "ana", "Bruno", "Alice");

        List<String> comA = ConsultaGenerica.buscar(nomes, n -> n.toLowerCase().startsWith("a"),
                String.CASE_INSENSITIVE_ORDER);

        assertEquals(List.of("Alice", "ana"), comA);
    }

    @Test
    void criterioNuloSelecionaTudoEOrdenacaoNulaMantemAOrdem() {
        List<Integer> numeros = List.of(3, 1, 2);

        assertEquals(List.of(3, 1, 2), ConsultaGenerica.buscar(numeros, null, null));
        assertEquals(List.of(3, 2, 1), ConsultaGenerica.buscar(numeros, null, Comparator.reverseOrder()));
    }

    @Test
    void naoAlteraAColecaoDeOrigemEDevolveListaImutavel() {
        List<Integer> origem = new ArrayList<>(List.of(5, 4, 3));

        List<Integer> resultado = ConsultaGenerica.buscar(origem, n -> n > 3, Comparator.naturalOrder());

        assertEquals(List.of(5, 4, 3), origem);
        assertEquals(List.of(4, 5), resultado);
        assertThrows(UnsupportedOperationException.class, () -> resultado.add(1));
        assertThrows(NullPointerException.class, () -> ConsultaGenerica.buscar(null, null, null));
    }

    @Test
    void aceitaCriterioEOrdenacaoDeSuperclasse() {
        AtendimentoEmergencia tarde = emergencia(Prioridade.BAIXA, LocalDateTime.of(2026, 5, 10, 10, 0));
        AtendimentoEmergencia cedo = emergencia(Prioridade.ALTA, LocalDateTime.of(2026, 5, 10, 8, 0));
        Predicate<Atendimento> todos = a -> true;

        List<AtendimentoEmergencia> ordenadas = ConsultaGenerica.buscar(List.of(tarde, cedo), todos,
                OrdenacaoAtendimento.MAIS_ANTIGO.comparador());

        assertEquals(List.of(cedo, tarde), ordenadas);
    }

    @Test
    void criteriosPorSituacaoModalidadeEPeriodo() {
        ConsultaRotina consulta = new ConsultaRotina(paciente, clinico, LocalDate.of(2026, 5, 10),
                LocalTime.of(9, 0), "retorno", null);
        AtendimentoEmergencia emergencia = emergencia(Prioridade.ALTA, LocalDateTime.of(2026, 6, 1, 8, 0));
        Internacao internacao = new Internacao(paciente, clinico, new Quarto("101", 1, 2, TipoQuarto.ENFERMARIA),
                LocalDate.of(2026, 5, 20), null);
        List<Atendimento> todos = List.of(consulta, emergencia, internacao);

        assertEquals(List.of(consulta),
                ConsultaGenerica.buscar(todos, CriteriosAtendimento.naSituacao("agendada"), null));
        assertEquals(List.of(internacao),
                ConsultaGenerica.buscar(todos, CriteriosAtendimento.naSituacao(Internacao.SITUACAO_ATIVA), null));
        assertEquals(List.of(emergencia),
                ConsultaGenerica.buscar(todos, CriteriosAtendimento.daModalidade(Modalidade.EMERGENCIA), null));
        assertEquals(List.of(consulta, internacao), ConsultaGenerica.buscar(todos,
                CriteriosAtendimento.noPeriodo(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31)), null));
        assertEquals(3, ConsultaGenerica.buscar(todos, CriteriosAtendimento.naSituacao(null), null).size());
    }

    @Test
    void criteriosCombinadosComAndEOrdemMaisRecente() {
        ConsultaRotina maio = new ConsultaRotina(paciente, clinico, LocalDate.of(2026, 5, 10), LocalTime.of(9, 0),
                "retorno", null);
        ConsultaRotina junho = new ConsultaRotina(paciente, clinico, LocalDate.of(2026, 6, 10), LocalTime.of(9, 0),
                "retorno", null);
        AtendimentoEmergencia emergencia = emergencia(Prioridade.ALTA, LocalDateTime.of(2026, 6, 1, 8, 0));

        Predicate<Atendimento> consultasAgendadas = CriteriosAtendimento.<Atendimento>daModalidade(Modalidade.CONSULTA)
                .and(CriteriosAtendimento.naSituacao("AGENDADA"));

        assertEquals(List.of(junho, maio), ConsultaGenerica.buscar(List.of(maio, emergencia, junho),
                consultasAgendadas, OrdenacaoAtendimento.MAIS_RECENTE.comparador()));
    }

    @Test
    void ordenacoesDaFilaDeEmergencia() {
        AtendimentoEmergencia baixaCedo = emergencia(Prioridade.BAIXA, LocalDateTime.of(2026, 5, 10, 7, 0));
        AtendimentoEmergencia criticaTarde = emergencia(Prioridade.CRITICA, LocalDateTime.of(2026, 5, 10, 9, 0));
        AtendimentoEmergencia semTriagem = emergencia(null, LocalDateTime.of(2026, 5, 10, 8, 0));
        List<AtendimentoEmergencia> fila = List.of(baixaCedo, criticaTarde, semTriagem);

        assertEquals(List.of(criticaTarde, baixaCedo, semTriagem), ConsultaGenerica.buscar(fila,
                AtendimentoEmergencia::isAguardando, OrdenacaoFilaEmergencia.PRIORIDADE.comparador()));
        assertEquals(List.of(baixaCedo, semTriagem, criticaTarde), ConsultaGenerica.buscar(fila,
                AtendimentoEmergencia::isAguardando, OrdenacaoFilaEmergencia.CHEGADA.comparador()));
    }

    private AtendimentoEmergencia emergencia(Prioridade prioridade, LocalDateTime chegada) {
        return new AtendimentoEmergencia(paciente, clinico, prioridade, "Dor", chegada);
    }
}
