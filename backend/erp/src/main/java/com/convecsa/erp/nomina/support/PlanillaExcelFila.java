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
