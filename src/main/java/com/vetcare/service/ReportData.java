package com.vetcare.service;

import java.util.ArrayList;
import java.util.List;

/** Un reporte ya calculado: título, encabezados y filas de texto listas para mostrar o exportar. */
public record ReportData(String title, List<String> headers, List<String[]> rows) {

    /** Encabezado + filas, en el formato que reciben los exportadores. */
    public List<String[]> toExportRows() {
        List<String[]> all = new ArrayList<>();
        all.add(clean(headers.toArray(new String[0])));
        for (String[] row : rows) {
            all.add(clean(row));
        }
        return all;
    }

    // El CSV usa ";" como separador: un ";" o un salto de línea dentro de un dato rompería las columnas.
    private static String[] clean(String[] row) {
        String[] cleaned = new String[row.length];
        for (int i = 0; i < row.length; i++) {
            String cell = row[i] == null ? "" : row[i];
            cleaned[i] = cell.replace(';', ',').replace('\n', ' ').replace('\r', ' ');
        }
        return cleaned;
    }
}
