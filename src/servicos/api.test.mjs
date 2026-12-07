// Teste da integração front <-> API (fatia do Manoel). Rode com: npm test
// Confere se api.js monta as requisições no formato dos DTOs/controllers do Spring,
// adapta as respostas para as telas e repassa os erros da API (ErroResposta) para exibição.
// O fetch é substituído por um dublê, então o teste roda sem a API no ar.
import assert from "node:assert/strict";
import { test } from "node:test";
const chamadas = [];
let proxima = { status: 200, corpo: null };
globalThis.fetch = async (url, opcoes) => {
  chamadas.push({ url, metodo: opcoes.method, corpo: opcoes.body ? JSON.parse(opcoes.body) : undefined });
  const { status, corpo } = proxima;
  return { status, ok: status >= 200 && status < 300, text: async () => (corpo === null ? "" : JSON.stringify(corpo)) };
};
const api = await import("./api.js");
const ultima = () => chamadas.at(-1);

test("operações aceitas: requisições no formato dos DTOs e respostas adaptadas", async () => {
// Paciente
proxima = { status: 201, corpo: { id: 7, nome: "Ana", cpf: "529.982.247-25", dataNascimento: "1990-01-02", idade: 36, telefone: "(31) 99999-9999", email: "a@b.com",
  endereco: { logradouro: "Rua A", numero: "10", complemento: null, bairro: "Centro", cidade: "BH", uf: "MG", cep: "30110-000" } } };
const p = await api.pacientesApi.cadastrar({ nome: "Ana", cpf: "529.982.247-25", dataNascimento: "1990-01-02", telefone: "(31) 99999-9999", email: "a@b.com",
  endereco: { logradouro: "Rua A", numero: "10", complemento: "", bairro: "Centro", cidade: "BH", uf: "mg", cep: "30110-000" } });
assert.equal(ultima().url, "http://localhost:8080/pacientes"); assert.equal(ultima().metodo, "POST");
assert.deepEqual(Object.keys(ultima().corpo).sort(), ["cpf","dataNascimento","email","endereco","nome","telefone"]);
assert.equal(ultima().corpo.endereco.uf, "MG"); assert.equal(ultima().corpo.endereco.complemento, null);
assert.equal(p.endereco.complemento, ""); assert.equal(p.idade, 36);
assert.match(ultima().corpo.telefone, /^\(?\d{2}\)?\s?\d{4,5}-?\d{4}$/);
proxima = { status: 200, corpo: [{ id: 1, modalidade: "INTERNACAO", pacienteId: 7, profissionalId: 2, dataReferencia: "2026-12-01T00:00:00", situacao: "ATIVA", observacoes: null }] };
const at = await api.pacientesApi.atendimentos(7);
assert.equal(ultima().url, "http://localhost:8080/pacientes/7/atendimentos");
assert.deepEqual([at[0].data, at[0].horario], ["2026-12-01", "00:00"]);
proxima = { status: 204, corpo: null }; assert.equal(await api.pacientesApi.remover(7), null); assert.equal(ultima().metodo, "DELETE");

// Profissional (JsonTypeInfo por "tipo")
proxima = { status: 201, corpo: { tipo: "ESPECIALISTA", id: 3, nome: "Dra X", registroProfissional: "CRM-MG 12345", telefone: null, email: null, especialidade: "CARDIOLOGIA" } };
const prof = await api.profissionaisApi.cadastrar({ tipo: "ESPECIALISTA", nome: "Dra X", registroProfissional: "CRM-MG 12345", especialidade: "CARDIOLOGIA", areaCirurgica: null, telefone: "", email: "" });
assert.deepEqual(ultima().corpo, { tipo: "ESPECIALISTA", nome: "Dra X", registroProfissional: "CRM-MG 12345", telefone: null, email: null, especialidade: "CARDIOLOGIA" });
assert.equal(prof.especialidade, "CARDIOLOGIA");
await api.profissionaisApi.cadastrar({ tipo: "CIRURGIAO", nome: "Dr Y", registroProfissional: "CRM-MG 99999", areaCirurgica: "Cardíaca", especialidade: null });
assert.equal(ultima().corpo.areaCirurgica, "Cardíaca"); assert.ok(!("especialidade" in ultima().corpo));
await api.profissionaisApi.cadastrar({ tipo: "CLINICO_GERAL", nome: "Dr Z", registroProfissional: "CRM-MG 11111" });
assert.ok(!("especialidade" in ultima().corpo) && !("areaCirurgica" in ultima().corpo));

// Consulta
proxima = { status: 201, corpo: { id: 9, tipo: "ROTINA", pacienteId: 7, profissionalId: 3, data: "2026-12-10", horario: "08:00:00", status: "AGENDADA", motivo: "m", observacoesMedicas: null, especialidade: null } };
const c = await api.consultasApi.agendar({ tipo: "ROTINA", pacienteId: "7", profissionalId: "3", data: "2026-12-10", horario: "08:00", motivo: "m", observacoesMedicas: "", especialidade: "CARDIOLOGIA" });
assert.deepEqual(ultima().corpo, { tipo: "ROTINA", pacienteId: 7, profissionalId: 3, data: "2026-12-10", horario: "08:00", motivo: "m", observacoesMedicas: null, especialidade: null });
assert.equal(c.horario, "08:00");
for (const [acao, rota] of [["confirmar","confirmar"],["iniciar","iniciar"],["naoCompareceu","nao-compareceu"],["cancelar","cancelar"]]) {
  await api.consultasApi[acao](9); assert.equal(ultima().url, `http://localhost:8080/consultas/9/${rota}`); assert.equal(ultima().metodo, "PATCH");
}
await api.consultasApi.concluir(9, "ok"); assert.deepEqual(ultima().corpo, { observacoes: "ok" });
await api.consultasApi.reagendar(9, { data: "2026-12-11", horario: "09:30" });
assert.equal(ultima().metodo, "POST"); assert.deepEqual(ultima().corpo, { novaData: "2026-12-11", novoHorario: "09:30" });
proxima = { status: 200, corpo: [] };
await api.consultasApi.listar({ profissionalId: "3", status: "AGENDADA" });
assert.equal(ultima().url, "http://localhost:8080/consultas?profissionalId=3&status=AGENDADA");
await api.consultasApi.listar({ profissionalId: "", status: "" }); assert.equal(ultima().url, "http://localhost:8080/consultas");

// Quarto e internação
proxima = { status: 201, corpo: { id: 4, numero: "101", andar: 1, capacidadeMaxima: 2, tipo: "UTI", ocupacaoAtual: 0, situacao: "DISPONIVEL" } };
const q = await api.quartosApi.criar({ numeroIdentificacao: "101", andar: "1", capacidadeMaxima: "2", tipo: "UTI" });
assert.deepEqual(ultima().corpo, { numero: "101", andar: 1, capacidadeMaxima: 2, tipo: "UTI" });
assert.equal(q.numeroIdentificacao, "101");
proxima = { status: 200, corpo: [] }; await api.quartosApi.disponiveis(); assert.equal(ultima().url, "http://localhost:8080/quartos/disponiveis");
proxima = { status: 201, corpo: { id: 5, pacienteId: 7, profissionalId: 3, quartoId: 4, dataEntrada: "2026-12-07", dataPrevistaAlta: null, dataEfetivaAlta: null, observacoes: null, ativa: true, diasInternado: 0 } };
await api.internacoesApi.internar({ pacienteId: "7", profissionalId: "3", quartoId: "4", dataEntrada: "2026-12-07", dataPrevistaAlta: "", observacoes: "" });
assert.deepEqual(ultima().corpo, { pacienteId: 7, profissionalId: 3, quartoId: 4, dataEntrada: "2026-12-07", dataPrevistaAlta: null, observacoes: null });
await api.internacoesApi.darAlta(5, "2026-12-08");
assert.equal(ultima().url, "http://localhost:8080/internacoes/5/alta"); assert.deepEqual(ultima().corpo, { dataEfetivaAlta: "2026-12-08" });

// Indicadores
proxima = { status: 200, corpo: {} };
await api.indicadoresApi.consultasRealizadas("2026-12-01", "2026-12-07");
assert.equal(ultima().url, "http://localhost:8080/indicadores/consultas-realizadas?inicio=2026-12-01&fim=2026-12-07");
await api.indicadoresApi.ocupacaoQuartos(); assert.equal(ultima().url, "http://localhost:8080/indicadores/quartos");
await api.indicadoresApi.atendimentosPorModalidade(); assert.equal(ultima().url, "http://localhost:8080/indicadores/atendimentos-por-modalidade");
await api.indicadoresApi.atendimentosPorProfissional("2026-12-01", "2026-12-07");
assert.ok(ultima().url.startsWith("http://localhost:8080/indicadores/atendimentos-por-profissional?"));

});

test("operações recusadas: erros da API chegam à tela com a mensagem da exceção", async () => {
// Erros: corpo ErroResposta (409 com exceção nomeada) e falha de rede
proxima = { status: 409, corpo: { status: 409, mensagem: "Quarto 4 nao possui vaga disponivel", caminho: "/internacoes", detalhes: [] } };
await assert.rejects(api.internacoesApi.internar({ pacienteId: 1, profissionalId: 1, quartoId: 4, dataEntrada: "2026-12-07" }),
  (e) => e instanceof api.ErroApi && e.status === 409 && api.mensagemDeErro(e) === "Quarto 4 nao possui vaga disponivel");
proxima = { status: 400, corpo: { status: 400, mensagem: "Dados invalidos", detalhes: ["cpf: CPF invalido"] } };
await assert.rejects(api.pacientesApi.cadastrar({ endereco: {} }), (e) => api.mensagemDeErro(e) === "Dados invalidos (cpf: CPF invalido)");
globalThis.fetch = async () => { throw new TypeError("Failed to fetch"); };
await assert.rejects(api.carregarRegistros(), (e) => e.status === 0 && /Verifique se o back-end está rodando/.test(e.message));
});
