package br.pucminas.hospital.model;

import br.pucminas.hospital.model.enums.TipoProfissional;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Medico que realiza procedimentos cirurgicos na sua area. Os procedimentos ficam em
 * {@link ProcedimentoCirurgico} (responsavel = este profissional) e sao consultados pelo repositorio.
 */
@Entity
@DiscriminatorValue(TipoProfissional.Valor.CIRURGIAO)
public class Cirurgiao extends Medico {

    private String areaCirurgica;

    protected Cirurgiao() {
    }

    public Cirurgiao(String nome, String crm, String areaCirurgica) {
        super(nome, crm);
        this.areaCirurgica = areaCirurgica;
    }

    public String getAreaCirurgica() { return areaCirurgica; }

    public void setAreaCirurgica(String areaCirurgica) { this.areaCirurgica = areaCirurgica; }

    @Override
    public TipoProfissional getTipo() {
        return TipoProfissional.CIRURGIAO;
    }
}
