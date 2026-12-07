package br.pucminas.hospital.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.hospital.dto.AtendimentosPorProfissionalResponse;
import br.pucminas.hospital.dto.ConsultasRealizadasResponse;
import br.pucminas.hospital.dto.OcupacaoQuartosResponse;
import br.pucminas.hospital.model.enums.Modalidade;
import br.pucminas.hospital.service.IndicadorService;

@RestController
@RequestMapping("/indicadores")
public class IndicadorController {

    private final IndicadorService service;

    public IndicadorController(IndicadorService service) {
        this.service = service;
    }

    @GetMapping("/consultas-realizadas")
    public ConsultasRealizadasResponse consultasRealizadas(@RequestParam LocalDate inicio,
            @RequestParam LocalDate fim) {
        return service.consultasRealizadas(inicio, fim);
    }

    @GetMapping("/atendimentos-por-modalidade")
    public Map<Modalidade, Long> atendimentosPorModalidade(@RequestParam(required = false) LocalDate inicio,
            @RequestParam(required = false) LocalDate fim) {
        return service.atendimentosPorModalidade(inicio, fim);
    }

    @GetMapping("/quartos")
    public OcupacaoQuartosResponse ocupacaoQuartos() {
        return service.ocupacaoQuartos();
    }

    @GetMapping("/atendimentos-por-profissional")
    public List<AtendimentosPorProfissionalResponse> atendimentosPorProfissional(
            @RequestParam(required = false) LocalDate inicio, @RequestParam(required = false) LocalDate fim) {
        return service.atendimentosPorProfissional(inicio, fim);
    }
}
