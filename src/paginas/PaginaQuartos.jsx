import { useEffect, useMemo, useRef, useState } from "react";
import DetalhesInternacao from "../componentes/quartos/DetalhesInternacao";
import DetalhesQuarto from "../componentes/quartos/DetalhesQuarto";
import FormularioInternacao from "../componentes/quartos/FormularioInternacao";
import FormularioQuarto from "../componentes/quartos/FormularioQuarto";
import { nomePorId, rotuloSituacao } from "../componentes/quartos/formatoQuarto";
import ListaInternacoes from "../componentes/quartos/ListaInternacoes";
import ListaQuartos from "../componentes/quartos/ListaQuartos";
import { internacoesApi, mensagemDeErro, quartosApi } from "../servicos/api";
import { rotulo, TIPOS_QUARTO } from "../servicos/rotulos";
import "./PaginaQuartos.css";

export default function PaginaQuartos({
  quartos = [],
  internacoes = [],
  pacientes = [],
  profissionais = [],
  carregando = false,
  aoRecarregar,
}) {
  const [buscaQuarto, setBuscaQuarto] = useState("");
  const [filtroSituacao, setFiltroSituacao] = useState("");
  const [buscaInternacao, setBuscaInternacao] = useState("");
  const [somenteAtivas, setSomenteAtivas] = useState(false);
  const [modo, setModo] = useState(null);
  const [selecionado, setSelecionado] = useState(null);
  const [aviso, setAviso] = useState(null);
  const temporizadorAviso = useRef(null);

  useEffect(() => () => clearTimeout(temporizadorAviso.current), []);

  function mostrarAviso(mensagem, tipo = "sucesso") {
    setAviso({ mensagem, tipo });
    clearTimeout(temporizadorAviso.current);
    temporizadorAviso.current = setTimeout(() => setAviso(null), tipo === "sucesso" ? 3500 : 7000);
  }

  const quartosFiltrados = useMemo(() => {
    const termo = buscaQuarto.trim().toLowerCase();
    return quartos.filter((quarto) => {
      if (filtroSituacao && quarto.situacao !== filtroSituacao) return false;
      if (!termo) return true;
      const texto = [
        quarto.numeroIdentificacao,
        quarto.andar,
        rotulo(TIPOS_QUARTO, quarto.tipo),
        rotuloSituacao(quarto.situacao),
        quarto.situacao,
      ]
        .join(" ")
        .toLowerCase();
      return texto.includes(termo);
    });
  }, [buscaQuarto, filtroSituacao, quartos]);

  const internacoesFiltradas = useMemo(() => {
    const termo = buscaInternacao.trim().toLowerCase();
    return internacoes.filter((internacao) => {
      if (somenteAtivas && internacao.dataEfetivaAlta) return false;
      if (!termo) return true;
      const quarto = quartos.find((item) => String(item.id) === String(internacao.quartoId));
      const texto = [
        nomePorId(pacientes, internacao.pacienteId),
        nomePorId(profissionais, internacao.profissionalId),
        quarto?.numeroIdentificacao,
        internacao.dataEntrada,
        internacao.dataPrevistaAlta,
        internacao.dataEfetivaAlta,
        internacao.observacoes,
      ]
        .join(" ")
        .toLowerCase();
      return texto.includes(termo);
    });
  }, [buscaInternacao, internacoes, pacientes, profissionais, quartos, somenteAtivas]);

  function fecharPainel() {
    setModo(null);
    setSelecionado(null);
  }

  function abrir(proximoModo, registro = null) {
    setSelecionado(registro);
    setModo(proximoModo);
  }

  /** Quarto e internação andam juntos: ocupação e situação são recalculadas pela API. */
  async function atualizarLeitos() {
    try {
      await aoRecarregar(["quartos", "internacoes"]);
    } catch (erro) {
      mostrarAviso(`Operação gravada, mas as listas não foram atualizadas: ${mensagemDeErro(erro)}`, "exclusao");
    }
  }

  async function salvarQuarto(dados) {
    if (modo === "editar-quarto" && selecionado) {
      await quartosApi.atualizar(selecionado.id, dados);
      mostrarAviso("Quarto atualizado.");
    } else {
      await quartosApi.criar(dados);
      mostrarAviso("Quarto cadastrado.");
    }
    fecharPainel();
    await atualizarLeitos();
  }

  async function registrarInternacao(dados) {
    await internacoesApi.internar(dados);
    mostrarAviso("Internação registrada.");
    fecharPainel();
    await atualizarLeitos();
  }

  async function darAlta(internacao, dataEfetivaAlta) {
    await internacoesApi.darAlta(internacao.id, dataEfetivaAlta);
    const paciente = nomePorId(pacientes, internacao.pacienteId) || "Paciente";
    mostrarAviso(`Alta de ${paciente} registrada. A vaga do quarto foi liberada.`);
    fecharPainel();
    await atualizarLeitos();
  }

  const filtrosQuarto = Boolean(buscaQuarto.trim() || filtroSituacao);
  const filtrosInternacao = Boolean(buscaInternacao.trim() || somenteAtivas);
  const quantidadeQuartos = filtrosQuarto ? quartosFiltrados.length : quartos.length;
  const quantidadeInternacoes = filtrosInternacao ? internacoesFiltradas.length : internacoes.length;

  return (
    <section className="pagina-quartos">
      <div className="pagina-quartos__barra">
        <label className="pagina-quartos__busca" htmlFor="busca-quarto">
          <span>Buscar quarto</span>
          <input
            id="busca-quarto"
            type="search"
            value={buscaQuarto}
            placeholder="Número, andar, tipo ou status"
            onChange={(evento) => setBuscaQuarto(evento.target.value)}
          />
        </label>
        <label className="pagina-quartos__filtro" htmlFor="filtro-quarto">
          <span>Status</span>
          <select id="filtro-quarto" value={filtroSituacao} onChange={(evento) => setFiltroSituacao(evento.target.value)}>
            <option value="">Todos</option>
            <option value="DISPONIVEL">Disponível</option>
            <option value="OCUPADO">Ocupado</option>
          </select>
        </label>
        <p className="pagina-quartos__contagem">
          {carregando ? "Carregando..." : quantidadeQuartos === 1 ? "1 quarto" : `${quantidadeQuartos} quartos`}
        </p>
        <button type="button" className="pagina-quartos__novo" onClick={() => abrir("criar-quarto")}>
          Novo quarto
        </button>
      </div>

      {aviso ? (
        <p
          className={
            aviso.tipo === "exclusao" ? "pagina-quartos__aviso pagina-quartos__aviso--exclusao" : "pagina-quartos__aviso"
          }
          role="status"
        >
          {aviso.mensagem}
        </p>
      ) : null}

      <ListaQuartos
        quartos={quartosFiltrados}
        carregando={carregando}
        buscaAtiva={filtrosQuarto}
        aoCadastrar={() => abrir("criar-quarto")}
        aoEditar={(quarto) => abrir("editar-quarto", quarto)}
        aoDetalhar={(quarto) => abrir("detalhar-quarto", quarto)}
      />

      <h2 className="pagina-quartos__secao">Internações</h2>
      <div className="pagina-quartos__barra">
        <label className="pagina-quartos__busca" htmlFor="busca-internacao">
          <span>Buscar internação</span>
          <input
            id="busca-internacao"
            type="search"
            value={buscaInternacao}
            placeholder="Paciente, profissional ou quarto"
            onChange={(evento) => setBuscaInternacao(evento.target.value)}
          />
        </label>
        <label className="pagina-quartos__filtro pagina-quartos__marca" htmlFor="filtro-ativas">
          <input
            id="filtro-ativas"
            type="checkbox"
            checked={somenteAtivas}
            onChange={(evento) => setSomenteAtivas(evento.target.checked)}
          />
          <span>Somente em aberto</span>
        </label>
        <p className="pagina-quartos__contagem">
          {carregando
            ? "Carregando..."
            : quantidadeInternacoes === 1
              ? "1 internação"
              : `${quantidadeInternacoes} internações`}
        </p>
        <button type="button" className="pagina-quartos__novo" onClick={() => abrir("criar-internacao")}>
          Registrar internação
        </button>
      </div>

      <ListaInternacoes
        internacoes={internacoesFiltradas}
        pacientes={pacientes}
        profissionais={profissionais}
        quartos={quartos}
        carregando={carregando}
        buscaAtiva={filtrosInternacao}
        aoRegistrar={() => abrir("criar-internacao")}
        aoDetalhar={(internacao) => abrir("detalhar-internacao", internacao)}
        aoDarAlta={(internacao) => abrir("detalhar-internacao", internacao)}
      />

      {modo === "criar-quarto" || modo === "editar-quarto" ? (
        <FormularioQuarto
          key={selecionado?.id ?? "novo-quarto"}
          quarto={modo === "editar-quarto" ? selecionado : null}
          quartos={quartos}
          aoSalvar={salvarQuarto}
          aoCancelar={fecharPainel}
        />
      ) : null}

      {modo === "detalhar-quarto" && selecionado ? (
        <DetalhesQuarto
          quarto={selecionado}
          internacoes={internacoes}
          pacientes={pacientes}
          aoFechar={fecharPainel}
          aoEditar={(quarto) => abrir("editar-quarto", quarto)}
        />
      ) : null}

      {modo === "criar-internacao" ? (
        <FormularioInternacao
          pacientes={pacientes}
          profissionais={profissionais}
          aoSalvar={registrarInternacao}
          aoCancelar={fecharPainel}
        />
      ) : null}

      {modo === "detalhar-internacao" && selecionado ? (
        <DetalhesInternacao
          key={selecionado.id}
          internacao={selecionado}
          pacientes={pacientes}
          profissionais={profissionais}
          quartos={quartos}
          aoFechar={fecharPainel}
          aoDarAlta={darAlta}
        />
      ) : null}
    </section>
  );
}
