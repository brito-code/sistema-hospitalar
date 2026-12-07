package br.pucminas.hospital.model;

import java.time.LocalDateTime;

import br.pucminas.hospital.exception.ProfissionalIncompativelException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.enums.Modalidade;
import br.pucminas.hospital.model.enums.StatusProcedimento;
import br.pucminas.hospital.model.enums.TipoProfissional;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Cirurgia agendada para um paciente. Fluxo: AGENDADO -> EM_ANDAMENTO -> CONCLUIDO, ou AGENDADO -> CANCELADO.
 * O responsavel precisa ser {@link Cirurgiao} e o procedimento so e concluido depois de iniciado.
 */
@Entity
public class ProcedimentoCirurgico extends Atendimento {

    public static final int DURACAO_PADRAO_MINUTOS = 120;

    private String descricao;
    private String tipoCirurgia;
    // Coluna aceita nulo so para nao quebrar bancos antigos, onde a sala era um texto; o construtor exige a sala.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sala_id")
    private SalaCirurgica sala;
    private Integer duracaoPrevistaMinutos;
    private String observacoesPreOperatorias;
    private String observacoesPosOperatorias;

    private LocalDateTime dataHoraAgendada;
    private LocalDateTime dataHoraInicio;
    private LocalDateTime dataHoraFim;

    @Enumerated(EnumType.STRING)
    private StatusProcedimento status;

    protected ProcedimentoCirurgico() {
    }

    public ProcedimentoCirurgico(Paciente paciente, ProfissionalSaude responsavel, String descricao,
            String tipoCirurgia, SalaCirurgica sala, String observacoesPreOperatorias, LocalDateTime dataHoraAgendada,
            Integer duracaoPrevistaMinutos) {
        super(paciente, responsavel);
        if (descricao == null || descricao.isBlank()) {
            throw new RegraNegocioException("Descricao do procedimento e obrigatoria");
        }
        if (tipoCirurgia == null || tipoCirurgia.isBlank()) {
            throw new RegraNegocioException("Tipo de cirurgia e obrigatorio");
        }
        if (sala == null) {
            throw new RegraNegocioException("Sala cirurgica e obrigatoria");
        }
        if (dataHoraAgendada == null) {
            throw new RegraNegocioException("Data e hora do procedimento sao obrigatorias");
        }
        this.descricao = descricao.trim();
        this.tipoCirurgia = tipoCirurgia.trim();
        if (duracaoPrevistaMinutos != null && duracaoPrevistaMinutos <= 0) {
            throw new RegraNegocioException("Duracao prevista deve ser maior que zero");
        }
        this.sala = sala;
        this.duracaoPrevistaMinutos = duracaoPrevistaMinutos;
        this.observacoesPreOperatorias = observacoesPreOperatorias == null ? null : observacoesPreOperatorias.trim();
        this.dataHoraAgendada = dataHoraAgendada;
        this.status = StatusProcedimento.AGENDADO;
        exigirCirurgiao();
        if (responsavel instanceof Cirurgiao cirurgiao) {
            cirurgiao.registrarProcedimento(this);
        }
    }

    public void iniciar(LocalDateTime momento) {
        exigirCirurgiao();
        transitarPara(StatusProcedimento.EM_ANDAMENTO);
        this.dataHoraInicio = momento;
    }

    /** Usa o Template Method {@link #realizar(String)}: so conclui se a validacao da modalidade passar. */
    public void concluir(String observacoes, LocalDateTime momento) {
        realizar(observacoes);
        this.status = StatusProcedimento.CONCLUIDO;
        this.dataHoraFim = momento;
        if (observacoes != null && !observacoes.isBlank()) {
            this.observacoesPosOperatorias = observacoes.trim();
        }
    }

    public void cancelar() {
        transitarPara(StatusProcedimento.CANCELADO);
    }

    /** Regras da modalidade: responsavel cirurgiao e procedimento ja iniciado. */
    @Override
    protected void validarRealizacao() {
        exigirCirurgiao();
        if (status != StatusProcedimento.EM_ANDAMENTO) {
            throw new RegraNegocioException("Procedimento precisa ser iniciado antes de ser concluido"
                    + " (status atual: " + status + ")");
        }
    }

    /**
     * Usa getTipo() em vez de instanceof: o responsavel carregado do banco pode ser um proxy do Hibernate
     * (ProfissionalSaude), e instanceof Cirurgiao falharia nesse caso. A chamada do metodo chega no objeto real.
     */
    private void exigirCirurgiao() {
        ProfissionalSaude responsavel = getProfissionalResponsavel();
        if (responsavel == null || responsavel.getTipo() != TipoProfissional.CIRURGIAO) {
            throw new ProfissionalIncompativelException("Responsavel pelo procedimento cirurgico precisa ser um cirurgiao");
        }
    }

    private void transitarPara(StatusProcedimento destino) {
        if (status == null || !status.podeIrPara(destino)) {
            throw new RegraNegocioException("Transicao de status invalida: " + status + " -> " + destino);
        }
        this.status = destino;
    }

    @Override
    public boolean ocupaAgenda() {
        return status != StatusProcedimento.CANCELADO;
    }

    @Override
    public int getDuracaoMinutos() {
        return duracaoPrevistaMinutos != null ? duracaoPrevistaMinutos : DURACAO_PADRAO_MINUTOS;
    }

    @Override
    public LocalDateTime getDataReferencia() {
        return dataHoraAgendada;
    }

    @Override
    public Modalidade getModalidade() {
        return Modalidade.PROCEDIMENTO_CIRURGICO;
    }

    @Override
    public String getSituacao() {
        return status == null ? null : status.name();
    }

    public String getDescricao() { return descricao; }
    public String getTipoCirurgia() { return tipoCirurgia; }
    public SalaCirurgica getSala() { return sala; }
    public Integer getDuracaoPrevistaMinutos() { return duracaoPrevistaMinutos; }
    public String getObservacoesPreOperatorias() { return observacoesPreOperatorias; }
    public String getObservacoesPosOperatorias() { return observacoesPosOperatorias; }
    public LocalDateTime getDataHoraAgendada() { return dataHoraAgendada; }
    public LocalDateTime getDataHoraInicio() { return dataHoraInicio; }
    public LocalDateTime getDataHoraFim() { return dataHoraFim; }
    public StatusProcedimento getStatus() { return status; }
}
