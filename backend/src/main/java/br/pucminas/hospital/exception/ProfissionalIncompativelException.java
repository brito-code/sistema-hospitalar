package br.pucminas.hospital.exception;

/** O profissional nao pode realizar o atendimento pedido. */
public class ProfissionalIncompativelException extends RegraNegocioException {

    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}
