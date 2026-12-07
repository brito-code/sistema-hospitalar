# Sistema de Informação Hospitalar

**Pontifícia Universidade Católica de Minas Gerais**  
**Bacharelado em Engenharia de Software**  
**Programação Modular**

Hospitais de médio porte ainda dependem de registros manuais para pacientes, profissionais, consultas, internações e quartos. Esse controle disperso dificulta a organização dos atendimentos, aumenta o risco de erro e não oferece uma visão confiável para a rotina administrativa e médica.

Este projeto é a interface de um **Sistema de Informação Hospitalar**: um sistema para centralizar e gerenciar as informações dos atendimentos. A interface é modular, em React, e conversa com a API REST em Spring Boot, que persiste os dados no banco H2.

## Objetivo

Disponibilizar o gerenciamento das operações do hospital, cobrindo:

- cadastro e consulta de pacientes, com histórico de atendimentos;
- cadastro de profissionais da saúde;
- agendamento e controle de consultas;
- controle de internações e de quartos;
- respeito às regras de disponibilidade e de integridade dos dados.

O sistema completo previsto no trabalho também inclui modelagem orientada a objetos, arquitetura em camadas, API REST com Spring Boot, persistência em banco de dados, tratamento de exceções e testes. Nesta etapa, a interface está integrada à API: toda operação feita na tela é processada pela API e gravada no banco.

## Escopo

O sistema deve permitir:

- gerenciamento de pacientes;
- gerenciamento de profissionais da saúde;
- agendamento e controle de consultas;
- controle de internações;
- gerenciamento de quartos hospitalares;
- controle de disponibilidade de atendimento;
- registro do histórico de atendimentos;
- consulta de informações médicas e administrativas.

## Regras de negócio

1. Um paciente pode ter várias consultas e internações ao longo do tempo.
2. Cada consulta está ligada a um paciente e a um profissional responsável.
3. Um profissional não pode ter dois atendimentos no mesmo dia e horário.
4. Uma internação está ligada a um paciente e a um quarto disponível.
5. Um quarto não pode ultrapassar a capacidade máxima de ocupação.
6. O histórico de consultas e internações do paciente é mantido.
7. As operações respeitam a disponibilidade dos recursos e a integridade dos dados.

## Informações de cada entidade

| Entidade | Dados mínimos |
| --- | --- |
| Paciente | Nome, CPF, data de nascimento, telefone, endereço e e-mail |
| Profissional da saúde | Nome, registro profissional (CRM/COREN), especialidade, telefone e e-mail |
| Consulta | Paciente, profissional responsável, data, horário, motivo e observações médicas |
| Internação | Paciente, profissional responsável, quarto, data de entrada, data prevista de alta, data efetiva de alta e observações |
| Quarto | Número de identificação, andar, capacidade máxima e situação (`DISPONIVEL` ou `OCUPADO`) |

O detalhe do paciente reúne, numa linha do tempo, as consultas e as internações daquele paciente.

## Interface

A tela é feita com **React** e **Vite**. Estilos e lógica ficam fora do `index.html`: cada parte da interface tem seu componente e seu arquivo CSS.

```text
src/
├── recursos/estilos/          # Estilos globais e variáveis de tema
├── componentes/
│   ├── comum/                 # Cabeçalho e barra lateral
│   └── pacientes/             # Lista, formulário, detalhes e formatação
├── paginas/                   # Painel, pacientes, profissionais, consultas, emergências, cirurgias e quartos
├── servicos/
│   ├── api.js                 # Chamadas à API Spring (fetch) e adaptadores entre DTOs e telas
│   └── rotulos.js             # Textos de exibição dos enums da API (status, tipos, especialidades)
├── App.jsx
└── main.jsx
```

A navegação entre as seções fica no estado da aplicação. O `App.jsx` carrega pacientes, profissionais, consultas, quartos e internações da API ao abrir e recarrega a coleção afetada depois de cada gravação. Enquanto carrega, as telas mostram "Carregando..."; se a API estiver fora do ar ou recusar uma operação, a mensagem da API aparece na tela (no formulário, no detalhe ou numa faixa no topo, com botão para tentar de novo).

| Tela | Endpoints usados |
| --- | --- |
| Pacientes | `GET/POST/PUT/DELETE /pacientes`, histórico em `GET /pacientes/{id}/atendimentos` |
| Profissionais | `GET/POST/PUT/DELETE /profissionais` (tipo clínico geral, especialista ou cirurgião) |
| Consultas | `POST /consultas`; filtros de profissional e status em `GET /consultas?profissionalId=&status=`; ações `PATCH /consultas/{id}/confirmar`, `iniciar`, `concluir`, `nao-compareceu`, `cancelar` e `POST /consultas/{id}/reagendar` |
| Quartos e internações | `GET/POST/PUT /quartos`, `GET /quartos/disponiveis` no formulário de internação, `GET/POST /internacoes`, alta em `PATCH /internacoes/{id}/alta` |
| Emergências | `GET/POST /emergencias`, fila em `GET /emergencias/aguardando?ordem=`, `PATCH /emergencias/{id}/classificar`, `iniciar` e `concluir` |
| Cirurgias e salas | `GET/POST /procedimentos`, `PATCH /procedimentos/{id}/iniciar`, `concluir` e `cancelar`; `GET/POST/DELETE /salas-cirurgicas` |
| Painel | `GET /indicadores/consultas-realizadas`, `/atendimentos-por-modalidade`, `/quartos` e `/atendimentos-por-profissional` |

## Como executar

É necessário ter o [Node.js](https://nodejs.org/), o Java 17+ e o Maven instalados. Suba primeiro a API (seção **API (backend)** abaixo) e depois o front-end, em outro terminal:

```bash
npm install
npm run dev
```

O Vite informa o endereço local, em geral `http://localhost:5173/`. O front chama a API em `http://localhost:8080`; para outro endereço, crie um arquivo `.env` na raiz com `VITE_API_URL=http://servidor:porta`.

| Comando | Uso |
| --- | --- |
| `npm run dev` | Sobe a aplicação em desenvolvimento |
| `npm run build` | Gera a versão de produção em `dist/` |
| `npm run preview` | Serve a versão gerada |
| `npm run lint` | Verifica o código com o ESLint |

## API (backend)

O backend fica em `backend/`: Spring Boot 3.5, Java 17, Spring Data JPA e H2 em arquivo (perfil `h2`). Os dados ficam em `backend/data/`, que o Git ignora.

```bash
cd backend
mvn spring-boot:run   # API em http://localhost:8080
mvn test              # testes com banco H2 próprio, recriado a cada execução
```

Com a API no ar, o console do H2 abre em `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:file:./data/hospital`, usuário `sa`, senha vazia). Para usar outro banco, crie um `application-<perfil>.properties` e troque `spring.profiles.active`.

O front-end em Vite (porta 5173) já está liberado por CORS. Para outras origens, ajuste `hospital.cors.origens` no `application.properties`.

### Por que H2 (banco relacional)

O domínio é fortemente relacional: paciente, profissional, quarto e sala se ligam a atendimentos por chaves estrangeiras, e as regras de negócio dependem de integridade referencial (não existe internação sem quarto, nem consulta sem paciente e profissional) e de transações (a vaga do quarto e a reserva da sala precisam ser conferidas e gravadas juntas). Os atendimentos formam uma hierarquia (consulta de rotina e especializada, emergência, procedimento e internação), mapeada com herança JPA (`JOINED`), e o histórico de consultas por paciente, profissional e período se resolve com consultas e `JOIN`s. Um documento aninhado do MongoDB duplicaria paciente e profissional em cada atendimento e dificultaria essas verificações. O H2 em arquivo permite rodar o projeto sem instalar nada; como o acesso passa pelo Spring Data JPA, trocar por PostgreSQL exige só outro perfil de configuração.

### Pacientes

| Método | Rota | O que faz | Respostas |
| --- | --- | --- | --- |
| `POST` | `/pacientes` | Cadastra um paciente | `201`, `400` (dados inválidos), `409` (CPF já cadastrado) |
| `GET` | `/pacientes` | Lista em ordem alfabética; `?nome=` filtra pelo nome | `200` |
| `GET` | `/pacientes/{id}` | Busca um paciente | `200`, `404` |
| `PUT` | `/pacientes/{id}` | Atualiza os dados | `200`, `400`, `404`, `409` |
| `DELETE` | `/pacientes/{id}` | Exclui o paciente | `204`, `404`, `409` (tem atendimentos no histórico) |
| `GET` | `/pacientes/{id}/atendimentos` | Histórico de todas as modalidades, do mais antigo para o mais recente | `200`, `404` |

```json
{
  "nome": "Ana Clara Mendes",
  "cpf": "123.456.789-09",
  "dataNascimento": "1988-03-14",
  "telefone": "(31) 98812-3401",
  "email": "ana.mendes@email.com",
  "endereco": {
    "logradouro": "Rua da Bahia",
    "numero": "1200",
    "complemento": "Apto 301",
    "bairro": "Centro",
    "cidade": "Belo Horizonte",
    "uf": "MG",
    "cep": "30160-011"
  }
}
```

O CPF é aceito com ou sem máscara, validado pelos dígitos verificadores e guardado só com os 11 dígitos. A resposta devolve o CPF e o CEP com máscara e a idade calculada a partir da data de nascimento. Como o histórico de consultas e internações é mantido, um paciente que já teve atendimento não pode ser excluído.

O mesmo paciente não pode ter dois atendimentos simultâneos: consulta, procedimento e emergência não podem ter períodos que se cruzam, nem ficar em andamento ao mesmo tempo (`409` ao agendar ou iniciar). A verificação compara períodos (início + duração), e não só o horário igual: uma consulta às 09:15 conflita com outra das 09:00 (30 min) e não conflita com a das 09:30. Duração prevista: 30 min para consulta, 60 min a partir da chegada na emergência e, no procedimento, o valor de `duracaoPrevistaMinutos` (padrão 120). A internação não entra nessa regra, porque o paciente internado continua sendo consultado e operado.

### Emergências

| Método | Rota | O que faz | Respostas |
| --- | --- | --- | --- |
| `POST` | `/emergencias` | Registra a chegada do paciente (status `AGUARDANDO_AVALIACAO`) | `201`, `400`, `404` |
| `GET` | `/emergencias` | Lista; filtros `?pacienteId=` e `?status=` | `200`, `400` |
| `GET` | `/emergencias/aguardando` | Fila de espera; `?ordem=PRIORIDADE` (padrão: mais grave primeiro, empate por chegada) ou `?ordem=CHEGADA` | `200`, `400` |
| `GET` | `/emergencias/{id}` | Busca um atendimento | `200`, `404` |
| `PATCH` | `/emergencias/{id}/classificar` | Triagem: define a prioridade (`BAIXA`, `MODERADA`, `ALTA`, `CRITICA`) | `200`, `400`, `404`, `409` |
| `PATCH` | `/emergencias/{id}/iniciar` | `AGUARDANDO_AVALIACAO` → `EM_ATENDIMENTO` | `200`, `404`, `409` (sem prioridade) |
| `PATCH` | `/emergencias/{id}/concluir` | `EM_ATENDIMENTO` → `CONCLUIDO`; corpo opcional `{"observacoes": "..."}` | `200`, `404`, `409` |

```json
{
  "pacienteId": 1,
  "profissionalId": 1,
  "prioridade": "ALTA",
  "queixaPrincipal": "Dor no peito",
  "dataHoraChegada": "2026-11-10T14:30:00"
}
```

`prioridade` e `dataHoraChegada` são opcionais no cadastro (sem data, vale o momento atual), mas o atendimento só pode ser iniciado e concluído com a prioridade definida.

### Procedimentos cirúrgicos

| Método | Rota | O que faz | Respostas |
| --- | --- | --- | --- |
| `POST` | `/procedimentos` | Agenda um procedimento (status `AGENDADO`) | `201`, `400`, `404` (paciente, profissional ou sala), `409` (não é cirurgião, período do cirurgião ou do paciente ocupado, sala reservada) |
| `GET` | `/procedimentos` | Lista; filtros `?profissionalId=`, `?pacienteId=` e `?status=` | `200`, `400` |
| `GET` | `/procedimentos/{id}` | Busca um procedimento | `200`, `404` |
| `PATCH` | `/procedimentos/{id}/iniciar` | `AGENDADO` → `EM_ANDAMENTO` | `200`, `404`, `409` |
| `PATCH` | `/procedimentos/{id}/concluir` | `EM_ANDAMENTO` → `CONCLUIDO`; corpo opcional `{"observacoes": "..."}` | `200`, `404`, `409` (não iniciado) |
| `PATCH` | `/procedimentos/{id}/cancelar` | `AGENDADO` → `CANCELADO` | `200`, `404`, `409` |
| `GET` | `/profissionais/{id}/procedimentos` | Procedimentos do cirurgião (id, data agendada, status, paciente e descrição), por data agendada | `200`, `404`, `409` (não é cirurgião) |

```json
{
  "pacienteId": 1,
  "profissionalId": 2,
  "descricao": "Apendicectomia",
  "tipoCirurgia": "Geral",
  "salaId": 1,
  "dataHoraAgendada": "2026-11-20T09:00:00",
  "duracaoPrevistaMinutos": 120
}
```

O responsável precisa ser um profissional do tipo `CIRURGIAO`, e ele não pode ter outro atendimento em período que se cruze com o do procedimento. `duracaoPrevistaMinutos` é opcional (padrão 120). Procedimento cancelado libera o horário e a sala.

### Salas cirúrgicas

A sala é uma entidade própria: um procedimento reserva uma sala pelo período `dataHoraAgendada` + duração, e outro procedimento não cancelado não pode cruzar esse período na mesma sala (`409`). Sala que já recebeu procedimento fica no histórico e não pode ser excluída.

| Método | Rota | O que faz | Respostas |
| --- | --- | --- | --- |
| `POST` | `/salas-cirurgicas` | Cadastra a sala (`{"nome": "Sala 1"}`, nome único) | `201`, `400`, `409` |
| `GET` | `/salas-cirurgicas` | Lista por nome | `200` |
| `GET` | `/salas-cirurgicas/{id}` | Busca uma sala | `200`, `404` |
| `PUT` | `/salas-cirurgicas/{id}` | Renomeia | `200`, `400`, `404`, `409` |
| `DELETE` | `/salas-cirurgicas/{id}` | Exclui, se nunca foi usada | `204`, `404`, `409` |

### Profissionais disponíveis por área

`GET /profissionais?especialidade=CARDIOLOGIA` lista os especialistas da área. Com `&disponivelEm=2026-11-20T09:00:00`, mantém só quem está livre numa consulta que comece nesse instante (períodos conferidos como nas demais regras). Os dois filtros funcionam separados ou juntos.

### Quartos

`DELETE /quartos/{id}` exclui um quarto que nunca teve internação (`204`); com histórico de internações responde `409`, para manter o histórico. O tipo do quarto (`ENFERMARIA`, `APARTAMENTO` ou `UTI`) é uma decisão do grupo, já que o enunciado cita tipos sem defini-los; nenhuma regra de negócio depende dele.

### Decisões sobre o CRUD

Consultas, internações, emergências e procedimentos não têm `DELETE`: pela regra do histórico (nada se apaga), o equivalente é a ação de negócio (`cancelar`, `nao-compareceu`, `alta`). Alterar uma consulta marcada é feito por `reagendar`, que mantém a original no histórico como cancelada.

### Consulta genérica de atendimentos

As listagens usam uma única consulta genérica (`busca/ConsultaGenerica`), que recebe o critério (`Predicate`) e a ordenação (`Comparator`). Atendimentos de um paciente, consultas por profissional, atendimentos por situação, quartos disponíveis e a fila de emergência mudam só o critério e a ordenação que passam para ela.

| Método | Rota | O que faz | Respostas |
| --- | --- | --- | --- |
| `GET` | `/atendimentos` | Atendimentos de todas as modalidades; filtros combináveis `?pacienteId=`, `?profissionalId=`, `?situacao=` e `?modalidade=`; `?ordem=MAIS_ANTIGO` (padrão) ou `MAIS_RECENTE` | `200`, `400` |
| `GET` | `/consultas` | Aceita também `?ordem=MAIS_ANTIGO` ou `MAIS_RECENTE` | `200`, `400` |

`modalidade` é `CONSULTA`, `INTERNACAO`, `EMERGENCIA` ou `PROCEDIMENTO_CIRURGICO`. `situacao` é o status da modalidade (por exemplo `AGENDADA`, `EM_ATENDIMENTO`, `CONCLUIDO`); internação aparece como `ATIVA` ou `ALTA`.

### Indicadores

| Método | Rota | O que faz | Respostas |
| --- | --- | --- | --- |
| `GET` | `/indicadores/consultas-realizadas?inicio=&fim=` | Consultas `CONCLUIDA` no período (datas obrigatórias), no total e por tipo | `200`, `400`, `409` (fim antes do início) |
| `GET` | `/indicadores/atendimentos-por-modalidade` | Quantidade por modalidade; período `?inicio=&fim=` opcional | `200`, `400`, `409` |
| `GET` | `/indicadores/quartos` | Quartos disponíveis e ocupados, capacidade total e leitos ocupados | `200` |
| `GET` | `/indicadores/atendimentos-por-profissional` | Atendimentos de cada profissional, do maior total para o menor; período opcional | `200`, `400`, `409` |

```json
{
  "inicio": "2026-11-01",
  "fim": "2026-11-30",
  "total": 12,
  "porTipo": { "ROTINA": 9, "ESPECIALIZADA": 3 }
}
```

### Formato dos erros

Toda resposta de erro da API tem o mesmo corpo:

```json
{
  "timestamp": "2026-11-10T10:15:30.123",
  "status": 400,
  "mensagem": "Dados invalidos",
  "caminho": "/pacientes",
  "detalhes": ["cpf: CPF invalido", "endereco.cep: deve ter 8 digitos (00000-000)"]
}
```

`400` é dado inválido na requisição, `404` é recurso inexistente, `409` é regra de negócio ou conflito com o estado atual dos dados (CPF repetido, quarto lotado, alta inválida, horário ocupado, profissional incompatível) e `500` é erro inesperado, sem detalhes internos na resposta.
