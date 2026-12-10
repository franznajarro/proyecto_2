package pe.proyecto_2.util;

import com.google.common.base.Preconditions;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Exportación genérica a XLSX con Apache POI (RF-11). Se reutilizará en reportes de ventas e inventario. */
public final class ExcelUtil {

    private ExcelUtil() { }

    public static byte[] exportar(String hoja, List<String> cabeceras, List<List<Object>> filas) throws IOException {
        Preconditions.checkArgument(StringUtils.isNotBlank(hoja), "La hoja necesita un nombre");
        Preconditions.checkNotNull(cabeceras);
        Preconditions.checkNotNull(filas);

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(hoja);
            CellStyle estiloCab = wb.createCellStyle();
            Font negrita = wb.createFont();
            negrita.setBold(true);
            estiloCab.setFont(negrita);

            Row cab = sheet.createRow(0);
            for (int i = 0; i < cabeceras.size(); i++) {
                Cell c = cab.createCell(i);
                c.setCellValue(cabeceras.get(i));
                c.setCellStyle(estiloCab);
            }
            for (int r = 0; r < filas.size(); r++) {
                Row fila = sheet.createRow(r + 1);
                List<Object> datos = filas.get(r);
                for (int c = 0; c < datos.size(); c++) {
                    Object v = datos.get(c);
                    Cell celda = fila.createCell(c);
                    if (v instanceof Number n) {
                        celda.setCellValue(n.doubleValue());
                    } else {
                        celda.setCellValue(v == null ? "" : v.toString());
                    }
                }
            }
            for (int i = 0; i < cabeceras.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        }
    }
}
