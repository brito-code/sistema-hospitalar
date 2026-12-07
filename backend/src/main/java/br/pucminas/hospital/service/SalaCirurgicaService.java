package br.pucminas.hospital.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.dto.SalaCirurgicaRequest;
import br.pucminas.hospital.dto.SalaCirurgicaResponse;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.SalaCirurgica;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;
import br.pucminas.hospital.repository.SalaCirurgicaRepository;

@Service
@Transactional
public class SalaCirurgicaService {

    private final SalaCirurgicaRepository salas;
    private final ProcedimentoCirurgicoRepository procedimentos;

    public SalaCirurgicaService(SalaCirurgicaRepository salas, ProcedimentoCirurgicoRepository procedimentos) {
        this.salas = salas;
        this.procedimentos = procedimentos;
    }

    public SalaCirurgicaResponse criar(SalaCirurgicaRequest req) {
        if (salas.existsByNomeIgnoreCase(req.nome().trim())) {
            throw new RegraNegocioException("Ja existe sala cirurgica com o nome " + req.nome().trim());
        }
        return SalaCirurgicaResponse.de(salas.save(new SalaCirurgica(req.nome())));
    }

    @Transactional(readOnly = true)
    public List<SalaCirurgicaResponse> listar() {
        return salas.findAllByOrderByNome().stream().map(SalaCirurgicaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public SalaCirurgicaResponse buscar(Long id) {
        return SalaCirurgicaResponse.de(obter(id));
    }

    public SalaCirurgicaResponse atualizar(Long id, SalaCirurgicaRequest req) {
        SalaCirurgica sala = obter(id);
        if (salas.existsByNomeIgnoreCaseAndIdNot(req.nome().trim(), id)) {
            throw new RegraNegocioException("Ja existe sala cirurgica com o nome " + req.nome().trim());
        }
        sala.renomear(req.nome());
        return SalaCirurgicaResponse.de(sala);
    }

    /** RN6: sala que ja recebeu procedimento fica no historico e nao pode ser excluida. */
    public void remover(Long id) {
        SalaCirurgica sala = obter(id);
        if (procedimentos.existsBySalaId(id)) {
            throw new RegraNegocioException("Sala cirurgica possui procedimentos no historico e nao pode ser excluida");
        }
        salas.delete(sala);
    }

    private SalaCirurgica obter(Long id) {
        return salas.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Sala cirurgica", id));
    }
}
