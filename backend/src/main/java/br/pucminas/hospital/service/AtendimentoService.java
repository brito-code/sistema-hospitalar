package br.pucminas.hospital.service;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.busca.ConsultaGenerica;
import br.pucminas.hospital.busca.CriteriosAtendimento;
import br.pucminas.hospital.busca.OrdenacaoAtendimento;
import br.pucminas.hospital.dto.AtendimentoResponse;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.enums.Modalidade;
import br.pucminas.hospital.repository.AtendimentoRepository;

/** Listagens que atravessam todas as modalidades de atendimento. */
@Service
@Transactional(readOnly = true)
public class AtendimentoService {

    private final AtendimentoRepository atendimentos;

    public AtendimentoService(AtendimentoRepository atendimentos) {
        this.atendimentos = atendimentos;
    }

    /** Ponto unico de busca: o chamador decide o criterio e a ordenacao. */
    public List<AtendimentoResponse> buscar(Predicate<? super Atendimento> criterio,
            Comparator<? super Atendimento> ordenacao) {
        return ConsultaGenerica.buscar(atendimentos.findAll(), criterio, ordenacao).stream()
                .map(AtendimentoResponse::de)
                .toList();
    }

    /** Filtros opcionais combinados (paciente, profissional, situacao e modalidade). */
    public List<AtendimentoResponse> listar(Long pacienteId, Long profissionalId, String situacao,
            Modalidade modalidade, OrdenacaoAtendimento ordem) {
        Predicate<Atendimento> criterio = CriteriosAtendimento.<Atendimento>doPaciente(pacienteId)
                .and(CriteriosAtendimento.doProfissional(profissionalId))
                .and(CriteriosAtendimento.naSituacao(situacao))
                .and(CriteriosAtendimento.daModalidade(modalidade));
        OrdenacaoAtendimento ordenacao = ordem != null ? ordem : OrdenacaoAtendimento.MAIS_ANTIGO;
        return buscar(criterio, ordenacao.comparador());
    }
}
