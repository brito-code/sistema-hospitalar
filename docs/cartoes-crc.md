# Cartões CRC — Sistema Hospitalar

Pontifícia Universidade Católica de Minas Gerais  
Bacharelado em Engenharia de Software  
Programação Modular

Integrantes: Eli, Guilherme, Manoel, Samuel e Vinicius.

Cada cartão segue o modelo da disciplina: a classe, o que ela precisa conhecer ou fazer, e com quem colabora.

## Paciente

Responsabilidades

1. Conhecer nome, CPF, data de nascimento, telefone, e-mail e endereço.
2. Validar o CPF e recusar data de nascimento futura.
3. Calcular a idade em uma data de referência.
4. Acumular os atendimentos ao longo do tempo.
5. Entregar o histórico médico ordenado.

Colaborações

1. Pessoa
2. Endereco
3. HistoricoMedico
4. Atendimento

## Endereco

Responsabilidades

1. Conhecer logradouro, número, complemento, bairro, cidade, UF e CEP.
2. Normalizar UF e CEP.

Colaborações

1. Paciente

## HistoricoMedico

Responsabilidades

1. Conhecer os atendimentos do paciente.
2. Listar consultas, internações, emergências e procedimentos cirúrgicos.
3. Ordenar o histórico da data mais antiga para a mais recente.

Colaborações

1. Paciente
2. Atendimento
3. Consulta
4. Internacao
5. AtendimentoEmergencia
6. ProcedimentoCirurgico

## ProfissionalSaude

Responsabilidades

1. Conhecer nome, telefone, e-mail e registro profissional.
2. Informar o tipo do profissional.
3. Dizer se atende uma especialidade. Por padrão, não atende.

Colaborações

1. Pessoa
2. Especialidade
3. Atendimento

## Medico

Responsabilidades

1. Conhecer o CRM.
2. Reunir o que é comum a clínico geral, especialista e cirurgião.

Colaborações

1. ProfissionalSaude

## ClinicoGeral

Responsabilidades

1. Realizar consultas de rotina.
2. Encaminhar o paciente para uma especialidade.

Colaborações

1. Medico
2. Paciente
3. Especialidade
4. Encaminhamento
5. ConsultaRotina

## MedicoEspecialista

Responsabilidades

1. Conhecer a própria especialidade.
2. Atender somente consultas dessa especialidade.

Colaborações

1. Medico
2. Especialidade
3. ConsultaEspecializada

## Cirurgiao

Responsabilidades

1. Conhecer a área cirúrgica.
2. Registrar e reapresentar os procedimentos que realizou, inclusive depois de recarregar.

Colaborações

1. Medico
2. ProcedimentoCirurgico

## Atendimento

Responsabilidades

1. Conhecer paciente, profissional responsável e observações.
2. Validar a modalidade antes de registrar a realização.
3. Informar a data de referência do atendimento.

Colaborações

1. Paciente
2. ProfissionalSaude

## Consulta

Responsabilidades

1. Conhecer data, horário, motivo e situação.
2. Impedir transição de situação incompatível com o andamento.
3. Montar um novo agendamento ao reagendar, sem apagar o anterior.

Colaborações

1. Atendimento
2. StatusConsulta
3. Paciente
4. ProfissionalSaude

## ConsultaRotina

Responsabilidades

1. Representar a avaliação geral do paciente.
2. Realizar a consulta sem exigir especialidade.

Colaborações

1. Consulta
2. ClinicoGeral

## ConsultaEspecializada

Responsabilidades

1. Conhecer a especialidade solicitada.
2. Recusar a realização quando o profissional não atende essa especialidade.

Colaborações

1. Consulta
2. MedicoEspecialista
3. Especialidade

## AtendimentoEmergencia

Responsabilidades

1. Conhecer prioridade, queixa e hora de chegada.
2. Classificar, iniciar e concluir o atendimento.
3. Exigir prioridade antes de iniciar ou concluir.
4. Ordenar a fila pela gravidade e, no empate, por quem chegou antes.

Colaborações

1. Atendimento
2. Prioridade
3. StatusEmergencia

## DisponibilidadePaciente

Responsabilidades

1. Recusar dois atendimentos do mesmo paciente no mesmo dia e horário.
2. Recusar o início de um atendimento quando o paciente já está em outro.

Colaborações

1. ConsultaService
2. EmergenciaService
3. ProcedimentoService
4. AtendimentoIndisponivelException

## ProcedimentoCirurgico

Responsabilidades

1. Conhecer descrição, tipo de cirurgia, sala, data e hora previstas e efetivas.
2. Conhecer observações pré e pós-operatórias.
3. Exigir cirurgião responsável.
4. Impedir conclusão sem início.
5. Ocupar a sala apenas no período em que o procedimento não está cancelado.

Colaborações

1. Atendimento
2. Cirurgiao
3. StatusProcedimento
4. Paciente

## Internacao

Responsabilidades

1. Conhecer quarto, data de entrada, previsão de alta e alta efetiva.
2. Recusar internação em quarto sem vaga.
3. Registrar a alta, recusando alta repetida e data anterior à entrada.
4. Dizer se está ativa (sem alta) e informar a situação ATIVA ou ALTA.
5. Oferecer o critério ATIVA para as buscas.

Colaborações

1. Atendimento
2. Quarto
3. Paciente
4. ProfissionalSaude
5. QuartoSemVagasException
6. AltaInvalidaException

## Quarto

Responsabilidades

1. Conhecer número, andar, capacidade máxima, tipo e situação.
2. Contar a ocupação pelas internações ainda sem alta.
3. Dizer se tem vaga e ficar ocupado somente quando a ocupação atinge a capacidade.
4. Oferecer o critério DISPONIVEL para as buscas.

Colaborações

1. Internacao
2. TipoQuarto
3. SituacaoQuarto

O enunciado cita tipos de quarto e não define regra por tipo. `TipoQuarto` identifica enfermaria, apartamento e UTI. Nenhuma regra de vaga depende desse valor.
