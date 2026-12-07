package br.pucminas.hospital.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.hospital.dto.SalaCirurgicaRequest;
import br.pucminas.hospital.dto.SalaCirurgicaResponse;
import br.pucminas.hospital.service.SalaCirurgicaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/salas-cirurgicas")
public class SalaCirurgicaController {

    private final SalaCirurgicaService service;

    public SalaCirurgicaController(SalaCirurgicaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<SalaCirurgicaResponse> criar(@Valid @RequestBody SalaCirurgicaRequest req) {
        SalaCirurgicaResponse criada = service.criar(req);
        return ResponseEntity.created(URI.create("/salas-cirurgicas/" + criada.id())).body(criada);
    }

    @GetMapping
    public List<SalaCirurgicaResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public SalaCirurgicaResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    public SalaCirurgicaResponse atualizar(@PathVariable Long id, @Valid @RequestBody SalaCirurgicaRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }
}
