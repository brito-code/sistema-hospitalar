import { useEffect, useMemo, useRef, useState } from "react";
import DetalhesPaciente from "../componentes/pacientes/DetalhesPaciente";
import FormularioPaciente from "../componentes/pacientes/FormularioPaciente";
import { digitos, enderecoTexto } from "../componentes/pacientes/formatoPaciente";
import ListaPacientes from "../componentes/pacientes/ListaPacientes";
import { mensagemDeErro, pacientesApi } from "../servicos/api";
import "./PaginaPacientes.css";

export default function PaginaPacientes({
  consultas = [],
  internacoes = [],
  quartos = [],
  pacientes = [],
  profissionais = [],
  carregando = false,
  versao = 0,
  aoRecarregar,
}) {
  const [busca, setBusca] = useState("");
  const [modo, setModo] = useState(null);
  const [selecionado, setSelecionado] = useState(null);
  const [pendenteExclusao, setPendenteExclusao] = useState(null);
  const [excluindo, setExcluindo] = useState(false);
  const [aviso, setAviso] = useState(null);
  const temporizadorAviso = useRef(null);

  useEffect(() => () => clearTimeout(temporizadorAviso.current), []);

  function mostrarAviso(mensagem, tipo = "sucesso") {
    setAviso({ mensagem, tipo });
    clearTimeout(temporizadorAviso.current);
    temporizadorAviso.current = setTimeout(() => setAviso(null), tipo === "sucesso" ? 3500 : 7000);
  }

  async function atualizarLista() {
    try {
      await aoRecarregar(["pacientes"]);
    } catch (erro) {
      mostrarAviso(`Operação gravada, mas a lista não foi atualizada: ${mensagemDeErro(erro)}`, "exclusao");
    }
  }

  const filtrados = useMemo(() => {
    const termo = busca.trim().toLowerCase();
    if (!termo) return pacientes;
    const termoDigitos = digitos(termo);
    return pacientes.filter((paciente) => {
      const texto = [paciente.nome, paciente.cpf, paciente.email, paciente.telefone, enderecoTexto(paciente.endereco)]
        .join(" ")
        .toLowerCase();
      if (texto.includes(termo)) return true;
      if (!termoDigitos) return false;
      return digitos(paciente.cpf).includes(termoDigitos) || digitos(paciente.telefone).includes(termoDigitos);
    });
  }, [busca, pacientes]);

  function abrirCadastro() {
    setSelecionado(null);
    setModo("criar");
    setPendenteExclusao(null);
  }

  function abrirEdicao(paciente) {
    setSelecionado(paciente);
    setModo("editar");
    setPendenteExclusao(null);
  }

  function abrirDetalhes(paciente) {
    setSelecionado(paciente);
    setModo("detalhar");
  }

  function fecharPainel() {
    setModo(null);
    setSelecionado(null);
  }

  async function salvar(dados) {
    // Se a API recusar, o erro sobe para o formulário, que o exibe sem fechar.
    if (modo === "editar" && selecionado) {
      await pacientesApi.atualizar(selecionado.id, dados);
      mostrarAviso("Paciente atualizado.");
    } else {
      await pacientesApi.cadastrar(dados);
      mostrarAviso("Paciente cadastrado.");
    }
    fecharPainel();
    await atualizarLista();
  }

  async function confirmarExclusao() {
    if (!pendenteExclusao) return;
    setExcluindo(true);
    try {
      await pacientesApi.remover(pendenteExclusao.id);
      mostrarAviso(`${pendenteExclusao.nome} saiu da lista.`, "exclusao");
      if (selecionado?.id === pendenteExclusao.id) fecharPainel();
      await atualizarLista();
    } catch (erro) {
      mostrarAviso(`Não foi possível excluir: ${mensagemDeErro(erro)}`, "exclusao");
    } finally {
      setPendenteExclusao(null);
      setExcluindo(false);
    }
  }

  return (
    <section className="pagina-pacientes">
      <div className="pagina-pacientes__barra">
        <label className="pagina-pacientes__busca" htmlFor="busca-paciente">
          <span>Buscar paciente</span>
          <input
            id="busca-paciente"
            type="search"
            value={busca}
            placeholder="Nome, CPF, telefone, e-mail ou endereço"
            onChange={(evento) => setBusca(evento.target.value)}
          />
        </label>
        <p className="pagina-pacientes__contagem">
          {carregando ? "Carregando..." : `${pacientes.length} paciente(s)`}
        </p>
        <button type="button" className="pagina-pacientes__novo" onClick={abrirCadastro}>
          Novo paciente
        </button>
      </div>

      {aviso ? (
        <p
          className={
            aviso.tipo === "exclusao"
              ? "pagina-pacientes__aviso pagina-pacientes__aviso--exclusao"
              : "pagina-pacientes__aviso"
          }
          role="status"
        >
          {aviso.mensagem}
        </p>
      ) : null}

      {modo === "criar" || modo === "editar" ? (
        <FormularioPaciente
          key={selecionado?.id ?? "novo"}
          paciente={modo === "editar" ? selecionado : null}
          pacientes={pacientes}
          aoSalvar={salvar}
          aoCancelar={fecharPainel}
        />
      ) : null}

      <ListaPacientes
        pacientes={filtrados}
        carregando={carregando}
        buscaAtiva={busca.trim().length > 0}
        aoCadastrar={abrirCadastro}
        aoEditar={abrirEdicao}
        aoDetalhar={abrirDetalhes}
        aoExcluir={setPendenteExclusao}
      />

      {modo === "detalhar" && selecionado ? (
        <DetalhesPaciente
          paciente={selecionado}
          consultas={consultas}
          internacoes={internacoes}
          profissionais={profissionais}
          quartos={quartos}
          versao={versao}
          aoFechar={fecharPainel}
          aoEditar={abrirEdicao}
        />
      ) : null}

      {pendenteExclusao ? (
        <div className="pagina-pacientes__confirma" role="alertdialog" aria-labelledby="confirma-exclusao">
          <div className="pagina-pacientes__confirma-caixa">
            <h2 id="confirma-exclusao">Excluir paciente</h2>
            <p>
              Confirma a exclusão de <strong>{pendenteExclusao.nome}</strong>? Pacientes com atendimentos
              registrados não podem ser excluídos.
            </p>
            <div className="pagina-pacientes__confirma-acoes">
              <button type="button" onClick={() => setPendenteExclusao(null)} disabled={excluindo}>
                Cancelar
              </button>
              <button
                type="button"
                className="pagina-pacientes__excluir"
                onClick={confirmarExclusao}
                disabled={excluindo}
              >
                {excluindo ? "Excluindo..." : "Excluir"}
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </section>
  );
}
