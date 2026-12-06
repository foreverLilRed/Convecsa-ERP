package com.convecsa.erp.nomina.support;

import com.convecsa.erp.nomina.dto.BoletaConceptoExtraRequest;
import java.util.ArrayList;
import java.util.List;

public class PlanillaExcelFila {

    private int filaExcel;
    private String dni;
    private Integer diasTrabajados;
    private Boolean aplicaAsigFamiliar;
    private String afp;
    private String regimenPrevisional;
    private String cuspp;
    private String tipoComisionAfp;
    private String error;
    private final List<BoletaConceptoExtraRequest> extras = new ArrayList<>();

    public int getFilaExcel() {
        return filaExcel;
    }

    public void setFilaExcel(int filaExcel) {
        this.filaExcel = filaExcel;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public Integer getDiasTrabajados() {
        return diasTrabajados;
    }

    public void setDiasTrabajados(Integer diasTrabajados) {
        this.diasTrabajados = diasTrabajados;
    }

    public Boolean getAplicaAsigFamiliar() {
        return aplicaAsigFamiliar;
    }

    public void setAplicaAsigFamiliar(Boolean aplicaAsigFamiliar) {
        this.aplicaAsigFamiliar = aplicaAsigFamiliar;
    }

    public String getAfp() {
        return afp;
    }

    public void setAfp(String afp) {
        this.afp = afp;
    }

    public String getRegimenPrevisional() {
        return regimenPrevisional;
    }

    public void setRegimenPrevisional(String regimenPrevisional) {
        this.regimenPrevisional = regimenPrevisional;
    }

    public String getCuspp() {
        return cuspp;
    }

    public void setCuspp(String cuspp) {
        this.cuspp = cuspp;
    }

    public String getTipoComisionAfp() {
        return tipoComisionAfp;
    }

    public void setTipoComisionAfp(String tipoComisionAfp) {
        this.tipoComisionAfp = tipoComisionAfp;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public List<BoletaConceptoExtraRequest> getExtras() {
        return extras;
    }
}
