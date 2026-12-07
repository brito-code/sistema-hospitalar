package br.pucminas.hospital.service;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.busca.ConsultaGenerica;
import br.pucminas.hospital.dto.QuartoRequest;
import br.pucminas.hospital.dto.QuartoResponse;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.SituacaoQuarto;
import br.pucminas.hospital.repository.QuartoRepository;

@Service
@Transactional
public class QuartoService {

    private static final Comparator<Quarto> POR_ANDAR_E_NUMERO = Comparator.comparingInt(Quarto::getAndar)
            .thenComparing(Quarto::getNumero, Comparator.nullsLast(Comparator.<String>naturalOrder()));

    private final QuartoRepository quartos;

    public QuartoService(QuartoRepository quartos) {
        this.quartos = quartos;
    }

    public QuartoResponse criar(QuartoRequest req) {
        Quarto q = new Quarto(req.numero(), req.andar(), req.capacidadeMaxima(), req.tipo());
        return QuartoResponse.de(quartos.save(q));
    }

    /** Quartos na situacao pedida (ex.: quartos disponiveis), do andar mais baixo para o mais alto. */
    @Transactional(readOnly = true)
    public List<QuartoResponse> listar(SituacaoQuarto situacao) {
        return buscar(quarto -> situacao == null || quarto.getSituacao() == situacao, POR_ANDAR_E_NUMERO);
    }

    @Transactional(readOnly = true)
    public List<QuartoResponse> buscar(Predicate<? super Quarto> criterio, Comparator<? super Quarto> ordenacao) {
        return ConsultaGenerica.buscar(quartos.findAll(), criterio, ordenacao).stream()
                .map(QuartoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<QuartoResponse> listarDisponiveis() {
        return buscar(Quarto.DISPONIVEL, POR_ANDAR_E_NUMERO);
    }

    @Transactional(readOnly = true)
    public QuartoResponse buscar(Long id) {
        return QuartoResponse.de(obter(id));
    }

    public QuartoResponse atualizar(Long id, QuartoRequest req) {
        Quarto q = quartos.buscarComTrava(id).orElseThrow(() -> new RecursoNaoEncontradoException("Quarto", id));
        // RN5/RN7: nao reduzir a capacidade abaixo da ocupacao atual.
        if (req.capacidadeMaxima() < q.getOcupacaoAtual()) {
            throw new RegraNegocioException("Capacidade maxima menor que a ocupacao atual (" + q.getOcupacaoAtual() + ")");
        }
        q.atualizar(req.numero(), req.andar(), req.capacidadeMaxima(), req.tipo());
        return QuartoResponse.de(q);
    }

    /** RN6: quarto que ja teve internacao fica no historico e nao pode ser excluido. */
    public void remover(Long id) {
        Quarto q = obter(id);
        if (!q.getInternacoes().isEmpty()) {
            throw new RegraNegocioException("Quarto possui internacoes no historico e nao pode ser excluido");
        }
        quartos.delete(q);
    }

    private Quarto obter(Long id) {
        return quartos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Quarto", id));
    }
}
