package br.pucminas.hospital.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.dto.ConclusaoRequest;
import br.pucminas.hospital.dto.ProcedimentoRequest;
import br.pucminas.hospital.dto.ProcedimentoResponse;
import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.model.ProfissionalSaude;
import br.pucminas.hospital.model.SalaCirurgica;
import br.pucminas.hospital.model.enums.StatusProcedimento;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.SalaCirurgicaRepository;

@Service
@Transactional
public class ProcedimentoService {

    private final ProcedimentoCirurgicoRepository procedimentos;
    private final PacienteRepository pacientes;
    private final ProfissionalSaudeRepository profissionais;
    private final DisponibilidadeProfissional disponibilidade;
    private final DisponibilidadePaciente disponibilidadePaciente;
    private final SalaCirurgicaRepository salas;

    public ProcedimentoService(ProcedimentoCirurgicoRepository procedimentos, PacienteRepository pacientes,
            ProfissionalSaudeRepository profissionais, DisponibilidadeProfissional disponibilidade,
            DisponibilidadePaciente disponibilidadePaciente,
            SalaCirurgicaRepository salas) {
        this.procedimentos = procedimentos;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.disponibilidade = disponibilidade;
        this.disponibilidadePaciente = disponibilidadePaciente;
        this.salas = salas;
    }

    public ProcedimentoResponse agendar(ProcedimentoRequest req) {
        Paciente paciente = pacientes.findById(req.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente", req.pacienteId()));
        ProfissionalSaude profissional = profissionais.findById(req.profissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional", req.profissionalId()));

        SalaCirurgica sala = salas.findById(req.salaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala cirurgica", req.salaId()));

        ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(paciente, profissional, req.descricao(),
                req.tipoCirurgia(), sala, req.observacoesPreOperatorias(), req.dataHoraAgendada(),
                req.duracaoPrevistaMinutos());
        int duracao = procedimento.getDuracaoMinutos();
        disponibilidade.garantirLivre(req.profissionalId(), req.dataHoraAgendada(), duracao);
        disponibilidadePaciente.garantirLivre(req.pacienteId(), req.dataHoraAgendada(), duracao);
        LocalDateTime fim = req.dataHoraAgendada().plusMinutes(duracao);
        if (procedimentos.findBySalaId(sala.getId()).stream()
                .anyMatch(outro -> outro.sobrepoe(req.dataHoraAgendada(), fim))) {
            throw new AtendimentoIndisponivelException("Sala cirurgica ja reservada neste periodo");
        }
        return ProcedimentoResponse.de(procedimentos.save(procedimento));
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoResponse> listar(Long profissionalId, Long pacienteId, StatusProcedimento status) {
        return procedimentos.filtrar(profissionalId, pacienteId, status).stream()
                .map(ProcedimentoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ProcedimentoResponse buscar(Long id) {
        return ProcedimentoResponse.de(obter(id));
    }

    public ProcedimentoResponse iniciar(Long id) {
        ProcedimentoCirurgico procedimento = obter(id);
        procedimento.iniciar(LocalDateTime.now());
        disponibilidadePaciente.garantirSemOutroEmAndamento(procedimento.getPaciente().getId(), id);
        return ProcedimentoResponse.de(procedimento);
    }

    public ProcedimentoResponse concluir(Long id, ConclusaoRequest req) {
        ProcedimentoCirurgico procedimento = obter(id);
        procedimento.concluir(req != null ? req.observacoes() : null, LocalDateTime.now());
        return ProcedimentoResponse.de(procedimento);
    }

    public ProcedimentoResponse cancelar(Long id) {
        ProcedimentoCirurgico procedimento = obter(id);
        procedimento.cancelar();
        return ProcedimentoResponse.de(procedimento);
    }

    private ProcedimentoCirurgico obter(Long id) {
        return procedimentos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Procedimento cirurgico", id));
    }
}
