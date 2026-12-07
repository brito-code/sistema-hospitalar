package br.pucminas.hospital.service;

import br.pucminas.hospital.repository.SalaCirurgicaRepository;
import br.pucminas.hospital.model.SalaCirurgica;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import br.pucminas.hospital.dto.ProcedimentoRequest;
import br.pucminas.hospital.dto.ProcedimentoResponse;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.ProcedimentoCirurgico;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProcedimentoCirurgicoRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;

@SpringBootTest
class SalaCirurgicaTest {

    @Autowired ProcedimentoService service;
    @Autowired ProcedimentoCirurgicoRepository procedimentos;
    @Autowired PacienteRepository pacientes;
    @Autowired SalaCirurgicaRepository salas;
    @Autowired ProfissionalSaudeRepository profissionais;

    @Test
    void salaOcupadaNoPeriodoEProcedimentoVoltaLigadoAoCirurgiao() {
        Paciente paciente = pacientes.save(new Paciente("Helena"));
        Paciente outraPaciente = pacientes.save(new Paciente("Marta"));
        Cirurgiao cirurgiao = (Cirurgiao) profissionais.save(new Cirurgiao("Dr. Sala", "CRM-SALA-V1", "Geral"));
        Cirurgiao outro = (Cirurgiao) profissionais.save(new Cirurgiao("Dr. Outro", "CRM-SALA-V2", "Geral"));

        LocalDateTime inicio = LocalDateTime.of(2026, 11, 2, 8, 0);
        LocalDateTime meio = LocalDateTime.of(2026, 11, 2, 10, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 11, 2, 12, 0);

        ProcedimentoCirurgico feito = new ProcedimentoCirurgico(paciente, cirurgiao, "Colecistectomia", "Geral",
                salas.save(new SalaCirurgica("Sala Aurora")), "jejum de 8h", inicio, 240);
        feito.iniciar(inicio);
        feito.concluir("sem intercorrencias", fim);
        procedimentos.saveAndFlush(feito);

        RegraNegocioException conflito = assertThrows(RegraNegocioException.class,
                () -> service.agendar(pedido(outraPaciente.getId(), outro.getId(), "Sala Aurora", meio)));
        assertTrue(conflito.getMessage().contains("Sala cirurgica"));

        ProcedimentoResponse depois = service.agendar(pedido(paciente.getId(), outro.getId(), "Sala Aurora", fim));
        assertEquals("Geral", depois.tipoCirurgia());
        assertEquals("Sala Aurora", depois.sala());
        assertEquals("jejum de 8h", procedimentos.findAll().stream()
                .filter(p -> p.getDescricao().equals("Colecistectomia"))
                .findFirst().orElseThrow().getObservacoesPreOperatorias());
        assertEquals("sem intercorrencias", procedimentos.findAll().stream()
                .filter(p -> p.getDescricao().equals("Colecistectomia"))
                .findFirst().orElseThrow().getObservacoesPosOperatorias());

        Cirurgiao recarregado = profissionais.buscarCirurgiaoComProcedimentos(cirurgiao.getId()).orElseThrow();
        assertEquals(1, recarregado.getProcedimentos().size());
        assertEquals("Colecistectomia", recarregado.getProcedimentos().get(0).getDescricao());
        assertEquals("Geral", recarregado.getProcedimentos().get(0).getTipoCirurgia());
    }

    private ProcedimentoRequest pedido(Long pacienteId, Long profissionalId, String sala, LocalDateTime quando) {
        Long salaId = salas.findAll().stream().filter(s -> s.getNome().equals(sala)).findFirst().orElseThrow().getId();
        return new ProcedimentoRequest(pacienteId, profissionalId, "Apendicectomia", "Geral", salaId, null, quando, null);
    }
}
