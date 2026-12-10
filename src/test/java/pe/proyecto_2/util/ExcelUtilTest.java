package pe.proyecto_2.util;

import static org.junit.jupiter.api.Assertions.*;

import com.google.common.collect.ImmutableList;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ExcelUtilTest {

    @Test
    void generaXlsxConCabecerasYFilas() throws Exception {
        List<List<Object>> filas = ImmutableList.of(
            Arrays.<Object>asList("SKU-001", "Zapatillas", new BigDecimal("129.90"), 10));
        byte[] datos = ExcelUtil.exportar("Inventario",
            ImmutableList.of("Código", "Producto", "Precio", "Stock"), filas);

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(datos))) {
            Sheet hoja = wb.getSheet("Inventario");
            assertNotNull(hoja);
            assertEquals("Código", hoja.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Zapatillas", hoja.getRow(1).getCell(1).getStringCellValue());
            assertEquals(129.90, hoja.getRow(1).getCell(2).getNumericCellValue(), 0.001);
        }
    }

    @Test
    void rechazaHojaSinNombre() {
        assertThrows(IllegalArgumentException.class,
            () -> ExcelUtil.exportar(" ", ImmutableList.of("A"), ImmutableList.of()));
    }
}
