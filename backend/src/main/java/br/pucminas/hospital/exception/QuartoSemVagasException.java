package br.pucminas.hospital.exception;

/** RN4/RN5: quarto sem vaga disponivel. */
public class QuartoSemVagasException extends RegraNegocioException {

    public QuartoSemVagasException(Long quartoId) {
        super("Quarto " + quartoId + " nao possui vaga disponivel");
    }
}
