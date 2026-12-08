package br.pucminas.hospital.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.function.Predicate;

import br.pucminas.hospital.exception.AltaInvalidaException;
import br.pucminas.hospital.exception.QuartoSemVagasException;
import br.pucminas.hospital.model.enums.Modalidade;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class Internacao extends Atendimento {

    public static final String SITUACAO_ATIVA = "ATIVA";
    public static final String SITUACAO_ALTA = "ALTA";

    /** Criterio pronto para {@code InternacaoService.buscarInternacoes}: internacoes sem alta. */
    public static final Predicate<Internacao> ATIVA = Internacao::isAtiva;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quarto_id")
    private Quarto quarto;

    private LocalDate dataEntrada;
    private LocalDate dataPrevistaAlta;
    private LocalDate dataEfetivaAlta;

    protected Internacao() {
    }

    public Internacao(Paciente paciente, ProfissionalSaude profissional, Quarto quarto,
            LocalDate dataEntrada, LocalDate dataPrevistaAlta) {
        super(paciente, profissional);
        this.quarto = quarto;
        this.dataEntrada = dataEntrada;
        this.dataPrevistaAlta = dataPrevistaAlta;
    }

    /** Registra a internacao no quarto. Chamar depois de {@link #realizar(String)}. */
    public void alocarNoQuarto() {
        quarto.adicionarInternacao(this);
    }

    /** RN4/RN5: o quarto precisa ter vaga. */
    @Override
    protected void validarRealizacao() {
        if (!quarto.temVaga()) {
            throw new QuartoSemVagasException(quarto.getId());
        }
    }

    @Override
    public LocalDateTime getDataReferencia() {
        return dataEntrada.atStartOfDay();
    }

    public void darAlta(LocalDate dataAlta) {
        if (dataEfetivaAlta != null) {
            throw new AltaInvalidaException("Internacao ja recebeu alta em " + dataEfetivaAlta);
        }
        if (dataAlta == null) {
            throw new AltaInvalidaException("Data de alta e obrigatoria");
        }
        if (dataAlta.isBefore(dataEntrada)) {
            throw new AltaInvalidaException("Data de alta nao pode ser anterior a data de entrada");
        }
        this.dataEfetivaAlta = dataAlta;
    }

    public boolean isAtiva() {
        return dataEfetivaAlta == null;
    }

    @Override
    public Modalidade getModalidade() {
        return Modalidade.INTERNACAO;
    }

    /** Internacao nao tem enum de status: ATIVA enquanto nao recebe alta, ALTA depois. */
    @Override
    public String getSituacao() {
        return isAtiva() ? SITUACAO_ATIVA : SITUACAO_ALTA;
    }

    public long getDiasInternado() {
        return calcularDiasInternado(LocalDate.now());
    }

    /** Dias entre a entrada e a alta (ou a data de referencia, se ainda nao teve alta). Entrada futura conta 0. */
    public long calcularDiasInternado(LocalDate referencia) {
        LocalDate fim = dataEfetivaAlta != null ? dataEfetivaAlta : referencia;
        return Math.max(0, ChronoUnit.DAYS.between(dataEntrada, fim));
    }

    public Quarto getQuarto() { return quarto; }
    public LocalDate getDataEntrada() { return dataEntrada; }
    public LocalDate getDataPrevistaAlta() { return dataPrevistaAlta; }
    public LocalDate getDataEfetivaAlta() { return dataEfetivaAlta; }
}
