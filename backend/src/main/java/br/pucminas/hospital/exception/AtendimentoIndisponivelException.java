package br.pucminas.hospital.exception;

/** RN3/RN7: profissional, paciente ou sala ja estao ocupados com outro atendimento. */
public class AtendimentoIndisponivelException extends RegraNegocioException {

    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
