package br.pucminas.hospital.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.repository.AtendimentoRepository;

/**
 * Uma unica verificacao de horario do profissional, valendo para consulta,
 * procedimento cirurgico e emergencia. Compara periodos: dois atendimentos conflitam
 * quando o inicio de um cai antes do fim do outro, nao so quando comecam na mesma hora.
 */
@Service
public class DisponibilidadeProfissional {

    private final AtendimentoRepository atendimentos;

    public DisponibilidadeProfissional(AtendimentoRepository atendimentos) {
        this.atendimentos = atendimentos;
    }

    public void garantirLivre(Long profissionalId, LocalDateTime inicio, int duracaoMinutos) {
        if (ocupado(profissionalId, inicio, duracaoMinutos)) {
            throw new AtendimentoIndisponivelException("Profissional ja possui atendimento neste periodo");
        }
    }

    // shortcut: carrega o historico do profissional e filtra em memoria; trocar por consulta por faixa de datas se crescer.
    public boolean ocupado(Long profissionalId, LocalDateTime inicio, int duracaoMinutos) {
        LocalDateTime fim = inicio.plusMinutes(duracaoMinutos);
        return atendimentos.findByProfissionalResponsavelId(profissionalId).stream()
                .anyMatch(a -> a.sobrepoe(inicio, fim));
    }
}
