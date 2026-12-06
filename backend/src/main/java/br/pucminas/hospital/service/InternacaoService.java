package br.pucminas.hospital.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.busca.ConsultaGenerica;
import br.pucminas.hospital.dto.AltaRequest;
import br.pucminas.hospital.dto.InternacaoRequest;
import br.pucminas.hospital.dto.InternacaoResponse;
import br.pucminas.hospital.exception.InternacaoAtivaException;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProfissionalSaude;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.repository.InternacaoRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.QuartoRepository;

@Service
@Transactional
public class InternacaoService {

    private static final Comparator<Internacao> POR_DATA_DE_ENTRADA = Comparator.comparing(Internacao::getDataEntrada);

    private final InternacaoRepository internacoes;
    private final QuartoRepository quartos;
    private final PacienteRepository pacientes;
    private final ProfissionalSaudeRepository profissionais;

    public InternacaoService(InternacaoRepository internacoes, QuartoRepository quartos,
            PacienteRepository pacientes, ProfissionalSaudeRepository profissionais) {
        this.internacoes = internacoes;
        this.quartos = quartos;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
    }

    public InternacaoResponse internar(InternacaoRequest req) {
        Paciente paciente = pacientes.findById(req.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente", req.pacienteId()));
        ProfissionalSaude profissional = profissionais.findById(req.profissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional", req.profissionalId()));
        if (internacoes.existsByPacienteIdAndDataEfetivaAltaIsNull(paciente.getId())) {
            throw new InternacaoAtivaException(paciente.getId());
        }
        Quarto quarto = quartos.buscarComTrava(req.quartoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Quarto", req.quartoId()));

        Internacao internacao = new Internacao(paciente, profissional, quarto, req.dataEntrada(), req.dataPrevistaAlta());
        internacao.realizar(req.observacoes()); // valida vaga (RN4/RN5)
        internacao.alocarNoQuarto();
        return InternacaoResponse.de(internacoes.save(internacao));
    }

    /** Historico (entrada, saida e quarto) de todas as internacoes ou, com pacienteId, so as do paciente. */
    @Transactional(readOnly = true)
    public List<InternacaoResponse> listar(Long pacienteId) {
        if (pacienteId != null && !pacientes.existsById(pacienteId)) {
            throw new RecursoNaoEncontradoException("Paciente", pacienteId);
        }
        Predicate<Internacao> doPaciente = i -> pacienteId == null || i.getPaciente().getId().equals(pacienteId);
        return ConsultaGenerica.buscar(internacoes.findAllComQuartoEPaciente(), doPaciente, POR_DATA_DE_ENTRADA).stream()
                .map(InternacaoResponse::de).toList();
    }

    /**
     * Internacoes que satisfazem o criterio, sem nenhum filtro fixo. Exemplo:
     * {@code buscarInternacoes(Internacao.ATIVA)} ou
     * {@code buscarInternacoes(i -> i.getQuarto().getId().equals(id))}.
     * Quarto e paciente vem carregados, entao podem ser lidos fora da transacao.
     */
    @Transactional(readOnly = true)
    public List<Internacao> buscarInternacoes(Predicate<Internacao> criterio) {
        return ConsultaGenerica.buscar(internacoes.findAllComQuartoEPaciente(), criterio, null);
    }

    @Transactional(readOnly = true)
    public InternacaoResponse buscar(Long id) {
        return InternacaoResponse.de(obter(id));
    }

    public InternacaoResponse darAlta(Long id, AltaRequest req) {
        Internacao internacao = obter(id);
        LocalDate data = (req != null && req.dataEfetivaAlta() != null) ? req.dataEfetivaAlta() : LocalDate.now();
        internacao.darAlta(data); // a vaga e liberada porque a ocupacao conta so internacoes ativas
        return InternacaoResponse.de(internacao);
    }

    private Internacao obter(Long id) {
        return internacoes.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Internacao", id));
    }
}
