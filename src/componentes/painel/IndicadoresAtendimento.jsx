import { MODALIDADES, rotulo, TIPOS_PROFISSIONAL } from "../../servicos/rotulos";
import "./ConsultasDoDia.css";
import "./IndicadoresAtendimento.css";

/** Quantidade de atendimentos por modalidade (GET /indicadores/atendimentos-por-modalidade). */
export function AtendimentosPorModalidade({ porModalidade }) {
  const linhas = Object.keys(MODALIDADES).map((modalidade) => ({
    modalidade,
    total: Number(porModalidade?.[modalidade]) || 0,
  }));
  const maior = Math.max(1, ...linhas.map((linha) => linha.total));
  const soma = linhas.reduce((total, linha) => total + linha.total, 0);

  return (
    <section className="indicadores-atendimento" aria-label="Atendimentos por modalidade">
      <header>
        <h2>Atendimentos por modalidade</h2>
        <p>{soma === 1 ? "1 atendimento" : `${soma} atendimentos`}</p>
      </header>
      <ul className="indicadores-atendimento__barras">
        {linhas.map((linha) => (
          <li key={linha.modalidade}>
            <span>{rotulo(MODALIDADES, linha.modalidade)}</span>
            <div className="indicadores-atendimento__trilha" aria-hidden="true">
              <span style={{ width: `${(linha.total / maior) * 100}%` }} />
            </div>
            <strong>{linha.total}</strong>
          </li>
        ))}
      </ul>
    </section>
  );
}

/** Quantidade de atendimentos por profissional (GET /indicadores/atendimentos-por-profissional). */
export function AtendimentosPorProfissional({ porProfissional }) {
  const linhas = Array.isArray(porProfissional) ? [...porProfissional].sort((a, b) => b.total - a.total) : [];

  return (
    <section className="indicadores-atendimento" aria-label="Atendimentos por profissional">
      <header>
        <h2>Atendimentos por profissional</h2>
        <p>{linhas.length === 1 ? "1 profissional" : `${linhas.length} profissionais`}</p>
      </header>
      {linhas.length === 0 ? (
        <p className="indicadores-atendimento__vazio">Nenhum atendimento no período.</p>
      ) : (
        <table className="indicadores-atendimento__tabela">
          <thead>
            <tr>
              <th scope="col">Profissional</th>
              <th scope="col">Tipo</th>
              <th scope="col">Atendimentos</th>
            </tr>
          </thead>
          <tbody>
            {linhas.map((linha) => (
              <tr key={linha.profissionalId}>
                <td>{linha.nome}</td>
                <td>{rotulo(TIPOS_PROFISSIONAL, linha.tipo)}</td>
                <td>{linha.total}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
