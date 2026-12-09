package com.procureflow.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class DocumentRulesTest {
    @Test void csvEscapesAndBlocksFormulaInjection() {
        String csv = Csv.write(List.of("a", "b"), List.of(List.of("=1+1", "x,\"y\""), List.of(-5, "ok")));
        assertEquals("a,b\r\n'=1+1,\"x,\"\"y\"\"\"\r\n-5,ok\r\n", csv);
    }

    @Test void uploadsMustMatchDeclaredType() {
        byte[] pdf = "%PDF-1.7 body".getBytes(StandardCharsets.US_ASCII);
        assertDoesNotThrow(() -> FileRules.validate("application/pdf", pdf));
        assertThrows(IllegalArgumentException.class, () -> FileRules.validate("image/png", pdf));
        assertThrows(IllegalArgumentException.class, () -> FileRules.validate("text/html", pdf));
        assertThrows(IllegalArgumentException.class, () -> FileRules.validate("application/pdf", new byte[0]));
    }

    @Test void fileNamesAreSanitised() {
        assertEquals("passwd", FileRules.safeName("../../etc/passwd"));
        assertEquals("a_b.pdf", FileRules.safeName("C:\\tmp\\a<b.pdf"));
        assertEquals("document", FileRules.safeName(".."));
    }

    @Test void pdfIsPaginated() {
        String pdf = new String(SimplePdf.render(Collections.nCopies(61, "line (1) \\ é")), StandardCharsets.US_ASCII);
        assertTrue(pdf.startsWith("%PDF-1.4"));
        assertTrue(pdf.contains("/Count 2"));
        assertTrue(pdf.endsWith("%%EOF\n"));
    }
}
