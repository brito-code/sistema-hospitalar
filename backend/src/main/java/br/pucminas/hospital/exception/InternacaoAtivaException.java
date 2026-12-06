package br.pucminas.hospital.exception;

/** Paciente ja possui uma internacao ativa (sem alta): nao pode ser internado de novo. */
public class InternacaoAtivaException extends RegraNegocioException {

    public InternacaoAtivaException(Long pacienteId) {
        super("Paciente " + pacienteId + " ja possui uma internacao ativa e nao pode ser internado novamente");
    }
}
