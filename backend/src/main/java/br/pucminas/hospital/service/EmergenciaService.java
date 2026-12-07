package br.pucminas.hospital.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.busca.ConsultaGenerica;
import br.pucminas.hospital.busca.CriteriosAtendimento;
import br.pucminas.hospital.busca.OrdenacaoFilaEmergencia;
import br.pucminas.hospital.dto.ClassificacaoRequest;
import br.pucminas.hospital.dto.ConclusaoRequest;
import br.pucminas.hospital.dto.EmergenciaRequest;
import br.pucminas.hospital.dto.EmergenciaResponse;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.model.AtendimentoEmergencia;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProfissionalSaude;
import br.pucminas.hospital.model.enums.StatusEmergencia;
import br.pucminas.hospital.repository.AtendimentoEmergenciaRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;

@Service
@Transactional
public class EmergenciaService {

    private final AtendimentoEmergenciaRepository emergencias;
    private final PacienteRepository pacientes;
    private final ProfissionalSaudeRepository profissionais;
    private final DisponibilidadeProfissional disponibilidade;
    private final DisponibilidadePaciente disponibilidadePaciente;

    public EmergenciaService(AtendimentoEmergenciaRepository emergencias, PacienteRepository pacientes,
            ProfissionalSaudeRepository profissionais, DisponibilidadeProfissional disponibilidade,
            DisponibilidadePaciente disponibilidadePaciente) {
        this.emergencias = emergencias;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.disponibilidade = disponibilidade;
        this.disponibilidadePaciente = disponibilidadePaciente;
    }

    public EmergenciaResponse registrar(EmergenciaRequest req) {
        Paciente paciente = pacientes.findById(req.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente", req.pacienteId()));
        ProfissionalSaude profissional = profissionais.findById(req.profissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional", req.profissionalId()));
        LocalDateTime chegada = req.dataHoraChegada() != null ? req.dataHoraChegada() : LocalDateTime.now();

        AtendimentoEmergencia emergencia = new AtendimentoEmergencia(paciente, profissional, req.prioridade(),
                req.queixaPrincipal(), chegada);
        disponibilidade.garantirLivre(req.profissionalId(), chegada, AtendimentoEmergencia.DURACAO_PADRAO_MINUTOS);
        disponibilidadePaciente.garantirLivre(req.pacienteId(), chegada, AtendimentoEmergencia.DURACAO_PADRAO_MINUTOS);
        return EmergenciaResponse.de(emergencias.save(emergencia));
    }

    @Transactional(readOnly = true)
    public List<EmergenciaResponse> listar(Long pacienteId, StatusEmergencia status) {
        Predicate<AtendimentoEmergencia> criterio = CriteriosAtendimento.<AtendimentoEmergencia>doPaciente(pacienteId)
                .and(emergencia -> status == null || emergencia.getStatus() == status);
        return buscar(criterio, OrdenacaoFilaEmergencia.CHEGADA.comparador());
    }

    /**
     * Fila do pronto-socorro: so quem aguarda avaliacao, na ordem do {@link Comparator} recebido
     * (por exemplo {@link AtendimentoEmergencia#ORDEM_DA_FILA}, que poe a prioridade mais grave primeiro).
     */
    @Transactional(readOnly = true)
    public List<EmergenciaResponse> listarFila(Comparator<? super AtendimentoEmergencia> ordenacao) {
        return buscar(AtendimentoEmergencia::isAguardando, ordenacao);
    }

    @Transactional(readOnly = true)
    public List<EmergenciaResponse> buscar(Predicate<? super AtendimentoEmergencia> criterio,
            Comparator<? super AtendimentoEmergencia> ordenacao) {
        return ConsultaGenerica.buscar(emergencias.findAll(), criterio, ordenacao).stream()
                .map(EmergenciaResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmergenciaResponse buscar(Long id) {
        return EmergenciaResponse.de(obter(id));
    }

    public EmergenciaResponse classificar(Long id, ClassificacaoRequest req) {
        AtendimentoEmergencia emergencia = obter(id);
        emergencia.classificar(req.prioridade());
        return EmergenciaResponse.de(emergencia);
    }

    public EmergenciaResponse iniciar(Long id) {
        AtendimentoEmergencia emergencia = obter(id);
        emergencia.iniciarAtendimento(LocalDateTime.now());
        disponibilidadePaciente.garantirSemOutroEmAndamento(emergencia.getPaciente().getId(), id);
        return EmergenciaResponse.de(emergencia);
    }

    public EmergenciaResponse concluir(Long id, ConclusaoRequest req) {
        AtendimentoEmergencia emergencia = obter(id);
        emergencia.concluir(req != null ? req.observacoes() : null, LocalDateTime.now());
        return EmergenciaResponse.de(emergencia);
    }

    private AtendimentoEmergencia obter(Long id) {
        return emergencias.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento de emergencia", id));
    }
}
