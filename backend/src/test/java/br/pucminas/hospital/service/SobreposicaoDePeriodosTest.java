package br.pucminas.hospital.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospital.GeradorDeCpf;
import br.pucminas.hospital.dto.ConsultaRequest;
import br.pucminas.hospital.dto.ProcedimentoRequest;
import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.SalaCirurgica;
import br.pucminas.hospital.model.enums.TipoConsulta;
import br.pucminas.hospital.repository.PacienteRepository;
import br.pucminas.hospital.repository.ProfissionalSaudeRepository;
import br.pucminas.hospital.repository.SalaCirurgicaRepository;

/** Disponibilidade por periodo (nao so por horario identico) para profissional, paciente e sala cirurgica. */
@SpringBootTest
@Transactional
class SobreposicaoDePeriodosTest {

    @Autowired ConsultaService consultas;
    @Autowired ProcedimentoService procedimentos;
    @Autowired PacienteRepository pacientes;
    @Autowired ProfissionalSaudeRepository profissionais;
    @Autowired SalaCirurgicaRepository salas;

    final LocalDate dia = LocalDate.of(2044, 5, 10);
    Long ana, bia, clinico, outroClinico, cirurgiao, outroCirurgiao, sala;

    @BeforeEach
    void preparar() {
        ana = novoPaciente("Ana");
        bia = novoPaciente("Bia");
        clinico = profissionais.save(new ClinicoGeral("Dr. P", "CRM-MG 810001")).getId();
        outroClinico = profissionais.save(new ClinicoGeral("Dr. Q", "CRM-MG 810002")).getId();
        cirurgiao = profissionais.save(new Cirurgiao("Dr. R", "CRM-MG 810003", "Geral")).getId();
        outroCirurgiao = profissionais.save(new Cirurgiao("Dr. S", "CRM-MG 810004", "Geral")).getId();
        sala = salas.save(new SalaCirurgica("Sala periodo")).getId();
    }

    private Long novoPaciente(String nome) {
        return pacientes.save(new Paciente(nome, GeradorDeCpf.proximo(), LocalDate.of(1990, 1, 1), null, null, null))
                .getId();
    }

    private ConsultaRequest consulta(Long paciente, Long profissional, LocalTime horario) {
        return new ConsultaRequest(TipoConsulta.ROTINA, paciente, profissional, dia, horario, "retorno", null, null);
    }

    private ProcedimentoRequest cirurgia(Long paciente, Long profissional, LocalTime inicio, Integer minutos) {
        return new ProcedimentoRequest(paciente, profissional, "Apendicectomia", "Geral", sala, null,
                LocalDateTime.of(dia, inicio), minutos);
    }

    @Test
    void profissionalNaoAtendeDuasConsultasQueSeCruzam() {
        consultas.agendar(consulta(ana, clinico, LocalTime.of(9, 0)));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultas.agendar(consulta(bia, clinico, LocalTime.of(9, 15))));
        // colado no fim da primeira (09:30) esta livre
        assertDoesNotThrow(() -> consultas.agendar(consulta(bia, clinico, LocalTime.of(9, 30))));
    }

    @Test
    void pacienteNaoTemDoisAtendimentosQueSeCruzamComProfissionaisDiferentes() {
        consultas.agendar(consulta(ana, clinico, LocalTime.of(10, 0)));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultas.agendar(consulta(ana, outroClinico, LocalTime.of(10, 20))));
        assertDoesNotThrow(() -> consultas.agendar(consulta(ana, outroClinico, LocalTime.of(10, 30))));
    }

    @Test
    void salaCirurgicaNaoEReservadaEmPeriodosQueSeCruzam() {
        procedimentos.agendar(cirurgia(ana, cirurgiao, LocalTime.of(8, 0), 120));

        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> procedimentos.agendar(cirurgia(bia, outroCirurgiao, LocalTime.of(9, 30), 60)));
        assertTrue(erro.getMessage().contains("Sala cirurgica"));
        // um periodo curto antes do inicio da primeira tambem cruza se invadir as 08:00
        assertThrows(AtendimentoIndisponivelException.class,
                () -> procedimentos.agendar(cirurgia(bia, outroCirurgiao, LocalTime.of(7, 30), 60)));
        assertDoesNotThrow(() -> procedimentos.agendar(cirurgia(bia, outroCirurgiao, LocalTime.of(10, 0), 60)));
    }

    @Test
    void cirurgiaoEmCirurgiaLongaNaoRecebeConsultaNoMeio() {
        procedimentos.agendar(cirurgia(ana, cirurgiao, LocalTime.of(8, 0), 180));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultas.agendar(consulta(bia, cirurgiao, LocalTime.of(10, 0))));
    }
}
