package br.pucminas.hospital.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.hospital.busca.OrdenacaoAtendimento;
import br.pucminas.hospital.dto.AtendimentoResponse;
import br.pucminas.hospital.model.enums.Modalidade;
import br.pucminas.hospital.service.AtendimentoService;

@RestController
@RequestMapping("/atendimentos")
public class AtendimentoController {

    private final AtendimentoService service;

    public AtendimentoController(AtendimentoService service) {
        this.service = service;
    }

    /**
     * Atendimentos de todas as modalidades. Os filtros sao opcionais e combinaveis:
     * {@code ?pacienteId=} lista os atendimentos de um paciente, {@code ?situacao=} os de uma situacao.
     */
    @GetMapping
    public List<AtendimentoResponse> listar(@RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) Long profissionalId, @RequestParam(required = false) String situacao,
            @RequestParam(required = false) Modalidade modalidade,
            @RequestParam(defaultValue = "MAIS_ANTIGO") OrdenacaoAtendimento ordem) {
        return service.listar(pacienteId, profissionalId, situacao, modalidade, ordem);
    }
}
