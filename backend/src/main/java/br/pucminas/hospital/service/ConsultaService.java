package br.pucminas.hospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.busca.ConsultaGenerica;
import br.pucminas.hospital.busca.CriteriosAtendimento;
import br.pucminas.hospital.busca.OrdenacaoAtendimento;
import br.pucminas.hospital.dto.ConsultaRequest;
import br.pucminas.hospital.dto.ConsultaResponse;
import br.pucminas.hospital.dto.ReagendarRequest;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Consulta;
import br.pucminas.hospital.model.ConsultaEspecializada;
import br.pucminas.hospital.model.ConsultaRotina;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProfissionalSaude;
import br.pucminas.hospital.model.enums.StatusConsulta;
import br.pucminas.hospital.model.enums.TipoConsulta;
import br.pucminas.hospital.repository.ConsultaRepository;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;

@Service
@Transactional
public class ConsultaService {

    private final ConsultaRepository consultas;
    private final PacienteRepository pacientes;
    private final ProfissionalSaudeRepository profissionais;
    private final DisponibilidadeProfissional disponibilidade;
    private final DisponibilidadePaciente disponibilidadePaciente;

    public ConsultaService(ConsultaRepository consultas, PacienteRepository pacientes,
            ProfissionalSaudeRepository profissionais, DisponibilidadeProfissional disponibilidade,
            DisponibilidadePaciente disponibilidadePaciente) {
        this.consultas = consultas;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.disponibilidade = disponibilidade;
        this.disponibilidadePaciente = disponibilidadePaciente;
    }

    public ConsultaResponse agendar(ConsultaRequest req) {
        Paciente paciente = pacientes.findById(req.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente", req.pacienteId()));
        ProfissionalSaude profissional = profissionais.findById(req.profissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional", req.profissionalId()));

        Consulta consulta = criar(req, paciente, profissional);
        consulta.validarCompatibilidade();
        disponibilidade.garantirLivre(req.profissionalId(), LocalDateTime.of(req.data(), req.horario()),
                Consulta.DURACAO_PADRAO_MINUTOS);
        disponibilidadePaciente.garantirLivre(req.pacienteId(), LocalDateTime.of(req.data(), req.horario()),
                Consulta.DURACAO_PADRAO_MINUTOS);
        return ConsultaResponse.de(consultas.save(consulta));
    }

    /** Filtros opcionais montados como criterio da consulta generica (ex.: consultas de um profissional). */
    @Transactional(readOnly = true)
    public List<ConsultaResponse> listar(Long profissionalId, Long pacienteId, StatusConsulta status, LocalDate data,
            OrdenacaoAtendimento ordem) {
        Predicate<Consulta> criterio = CriteriosAtendimento.<Consulta>doProfissional(profissionalId)
                .and(CriteriosAtendimento.doPaciente(pacienteId))
                .and(consulta -> status == null || consulta.getStatus() == status)
                .and(consulta -> data == null || data.equals(consulta.getData()));
        OrdenacaoAtendimento ordenacao = ordem != null ? ordem : OrdenacaoAtendimento.MAIS_ANTIGO;
        return buscar(criterio, ordenacao.comparador());
    }

    @Transactional(readOnly = true)
    public List<ConsultaResponse> buscar(Predicate<? super Consulta> criterio, Comparator<? super Consulta> ordenacao) {
        return ConsultaGenerica.buscar(consultas.findAll(), criterio, ordenacao).stream()
                .map(ConsultaResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConsultaResponse buscar(Long id) {
        return ConsultaResponse.de(obter(id));
    }

    public ConsultaResponse confirmar(Long id) {
        Consulta consulta = obter(id);
        consulta.transitarPara(StatusConsulta.CONFIRMADA);
        return ConsultaResponse.de(consulta);
    }

    public ConsultaResponse cancelar(Long id) {
        Consulta consulta = obter(id);
        consulta.transitarPara(StatusConsulta.CANCELADA);
        return ConsultaResponse.de(consulta);
    }

    public ConsultaResponse iniciar(Long id) {
        Consulta consulta = obter(id);
        consulta.iniciarAtendimento();
        disponibilidadePaciente.garantirSemOutroEmAndamento(consulta.getPaciente().getId(), id);
        return ConsultaResponse.de(consulta);
    }

    public ConsultaResponse concluir(Long id, String observacoes) {
        Consulta consulta = obter(id);
        consulta.concluir(observacoes);
        return ConsultaResponse.de(consulta);
    }

    public ConsultaResponse naoCompareceu(Long id) {
        Consulta consulta = obter(id);
        consulta.marcarNaoComparecimento();
        return ConsultaResponse.de(consulta);
    }

    /**
     * Cancela a consulta original e grava outro agendamento. A vaga da original
     * deixa de bloquear o horario porque o conflito ignora canceladas.
     */
    public ConsultaResponse reagendar(Long id, ReagendarRequest req) {
        Consulta original = obter(id);
        original.transitarPara(StatusConsulta.CANCELADA);
        consultas.saveAndFlush(original);
        disponibilidade.garantirLivre(original.getProfissionalResponsavel().getId(),
                LocalDateTime.of(req.novaData(), req.novoHorario()), Consulta.DURACAO_PADRAO_MINUTOS);
        disponibilidadePaciente.garantirLivre(original.getPaciente().getId(),
                LocalDateTime.of(req.novaData(), req.novoHorario()), Consulta.DURACAO_PADRAO_MINUTOS);
        Consulta nova = original.reagendar(req.novaData(), req.novoHorario());
        return ConsultaResponse.de(consultas.save(nova));
    }

    private Consulta criar(ConsultaRequest req, Paciente paciente, ProfissionalSaude profissional) {
        if (req.tipo() == TipoConsulta.ESPECIALIZADA) {
            if (req.especialidade() == null) {
                throw new RegraNegocioException("Consulta especializada exige especialidade");
            }
            return new ConsultaEspecializada(paciente, profissional, req.data(), req.horario(), req.motivo(),
                    req.observacoesMedicas(), req.especialidade());
        }
        return new ConsultaRotina(paciente, profissional, req.data(), req.horario(), req.motivo(),
                req.observacoesMedicas());
    }

    private Consulta obter(Long id) {
        return consultas.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Consulta", id));
    }
}
