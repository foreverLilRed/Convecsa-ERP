package com.convecsa.erp.construccion.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.convecsa.erp.construccion.domain.CodigoTareoCc;
import com.convecsa.erp.construccion.entity.TareoCcDia;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DiasComputablesCcTest {

    @Test
    void periodoMensualNoCuentaElDomingoNiLosDiasSinHoras() {
        // Diciembre 2026: 31 dias, 4 domingos => 27 dias de lunes a sabado.
        List<TareoCcDia> dias = mesCompleto(2026, 12);

        assertEquals(27, DiasComputablesCc.diasLaborables(dias));
        assertEquals(0, DiasComputablesCc.diasComputables(dias));

        // Marca solo los dias de lunes a sabado con jornada completa.
        for (TareoCcDia dia : dias) {
            if (dia.getFecha().getDayOfWeek() != java.time.DayOfWeek.SUNDAY) {
                marcar(dia, CodigoTareoCc.LAB, "8.5");
            }
        }

        assertEquals(27, DiasComputablesCc.diasComputables(dias));
        assertEquals(0, new BigDecimal("229.50").compareTo(DiasComputablesCc.horasOrdinarias(dias)));
    }

    @Test
    void periodoMensualConDomingoTrabajadoNoSumaElDomingoAlJornal() {
        List<TareoCcDia> dias = mesCompleto(2026, 12);
        for (TareoCcDia dia : dias) {
            if (dia.getFecha().getDayOfWeek() == java.time.DayOfWeek.SUNDAY) {
                // El domingo trabajado se marca LAB para el dominical, pero no da jornal basico.
                marcar(dia, CodigoTareoCc.LAB, "8");
            } else {
                marcar(dia, CodigoTareoCc.LAB, "8.5");
            }
        }

        assertEquals(27, DiasComputablesCc.diasComputables(dias));
        assertEquals(0, new BigDecimal("229.50").compareTo(DiasComputablesCc.horasOrdinarias(dias)));
    }

    @Test
    void periodoMensualDescuentaFaltasYDescansosMedicos() {
        List<TareoCcDia> dias = mesCompleto(2026, 4);
        for (TareoCcDia dia : dias) {
            if (dia.getFecha().getDayOfWeek() == java.time.DayOfWeek.SUNDAY) {
                continue;
            }
            marcar(dia, CodigoTareoCc.LAB, "8.5");
        }
        // Una falta y un descanso medico dejan de ser dias computables.
        dias.stream().filter(d -> d.getFecha().equals(LocalDate.of(2026, 4, 6))).findFirst()
                .ifPresent(d -> marcar(d, CodigoTareoCc.F, "0"));
        dias.stream().filter(d -> d.getFecha().equals(LocalDate.of(2026, 4, 7))).findFirst()
                .ifPresent(d -> marcar(d, CodigoTareoCc.DM, "0"));

        // Abril 2026 tiene 30 dias con 4 domingos => 26 dias habiles; menos falta y DM = 24.
        assertEquals(26, DiasComputablesCc.diasLaborables(dias));
        assertEquals(24, DiasComputablesCc.diasComputables(dias));
    }

    @Test
    void periodoMensualNoSuperaElNumeroDeDiasHabiles() {
        List<TareoCcDia> dias = mesCompleto(2026, 2);
        for (TareoCcDia dia : dias) {
            marcar(dia, CodigoTareoCc.LAB, "8");
        }

        // Febrero 2026: 28 dias con 4 domingos => 24 habiles.
        assertEquals(24, DiasComputablesCc.diasLaborables(dias));
        assertEquals(24, DiasComputablesCc.diasComputables(dias));
    }

    @Test
    void periodoMensualConSoloDescansoMedicoNoGeneraDiasComputables() {
        List<TareoCcDia> dias = mesCompleto(2026, 4);
        dias.forEach(dia -> marcar(dia, CodigoTareoCc.DM, "0"));

        assertEquals(0, DiasComputablesCc.diasComputables(dias));
        assertEquals(0, BigDecimal.ZERO.compareTo(DiasComputablesCc.horasOrdinarias(dias)));
    }

    private static List<TareoCcDia> mesCompleto(int anio, int mes) {
        List<TareoCcDia> dias = new ArrayList<>();
        LocalDate cursor = LocalDate.of(anio, mes, 1);
        LocalDate fin = cursor.withDayOfMonth(cursor.lengthOfMonth());
        while (!cursor.isAfter(fin)) {
            TareoCcDia dia = new TareoCcDia();
            dia.setFecha(cursor);
            dia.setCodigo(CodigoTareoCc.SM);
            dia.setHorasOrd(BigDecimal.ZERO);
            dias.add(dia);
            cursor = cursor.plusDays(1);
        }
        return dias;
    }

    private static void marcar(TareoCcDia dia, CodigoTareoCc codigo, String horas) {
        dia.setCodigo(codigo);
        dia.setHorasOrd(new BigDecimal(horas));
    }
}
