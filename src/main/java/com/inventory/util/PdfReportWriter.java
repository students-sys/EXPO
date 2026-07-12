package com.inventory.util;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Penulis berkas PDF sederhana tanpa pustaka eksternal (murni java.nio),
 * dipakai untuk fitur "Download atau Export Laporan" (SDD 3.5 / R08).
 * Setiap objek PDF dan tabel xref dibangun dengan offset byte yang dihitung
 * secara presisi supaya berkas yang dihasilkan valid dibuka di pembaca PDF
 * standar (sudah diverifikasi dengan qpdf --check).
 */
public final class PdfReportWriter {

    private static final int LINES_PER_PAGE = 40;

    private PdfReportWriter() {
    }

    public static void write(Path target, List<String> lines) {
        byte[] data = build(lines);
        try {
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.write(target, data);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menulis berkas PDF: " + target, e);
        }
    }

    public static byte[] build(List<String> allLines) {
        List<List<String>> pages = new ArrayList<>();
        if (allLines.isEmpty()) {
            pages.add(new ArrayList<>());
        } else {
            for (int i = 0; i < allLines.size(); i += LINES_PER_PAGE) {
                pages.add(allLines.subList(i, Math.min(i + LINES_PER_PAGE, allLines.size())));
            }
        }
        int nPages = pages.size();

        int pageObjStart = 3;
        int contentObjStart = pageObjStart + nPages;
        int fontObjNum = contentObjStart + nPages;
        int totalObjs = fontObjNum;

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < nPages; i++) {
            if (i > 0) kids.append(' ');
            kids.append(pageObjStart + i).append(" 0 R");
        }

        String[] objs = new String[totalObjs + 1];

        objs[1] = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
        objs[2] = "2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + nPages + " >>\nendobj\n";

        for (int i = 0; i < nPages; i++) {
            int pageNum = pageObjStart + i;
            int contentNum = contentObjStart + i;
            objs[pageNum] = pageNum + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] " +
                    "/Contents " + contentNum + " 0 R /Resources << /Font << /F1 " + fontObjNum + " 0 R >> >> >>\nendobj\n";
        }

        for (int i = 0; i < nPages; i++) {
            int contentNum = contentObjStart + i;
            List<String> pLines = pages.get(i);
            StringBuilder stream = new StringBuilder();
            stream.append("BT /F1 12 Tf 50 760 Td\n");
            for (int j = 0; j < pLines.size(); j++) {
                if (j > 0) stream.append("0 -16 Td\n");
                stream.append('(').append(escape(pLines.get(j))).append(") Tj\n");
            }
            stream.append("ET");
            String streamStr = stream.toString();
            int length = streamStr.getBytes(StandardCharsets.ISO_8859_1).length;
            objs[contentNum] = contentNum + " 0 obj\n<< /Length " + length + " >>\nstream\n" + streamStr + "\nendstream\nendobj\n";
        }

        objs[fontObjNum] = fontObjNum + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n";

        StringBuilder buf = new StringBuilder();
        buf.append("%PDF-1.4\n");
        int[] offsets = new int[totalObjs + 1];
        for (int num = 1; num <= totalObjs; num++) {
            offsets[num] = buf.toString().getBytes(StandardCharsets.ISO_8859_1).length;
            buf.append(objs[num]);
        }

        int xrefOffset = buf.toString().getBytes(StandardCharsets.ISO_8859_1).length;
        buf.append("xref\n0 ").append(totalObjs + 1).append('\n');
        buf.append("0000000000 65535 f \n");
        for (int num = 1; num <= totalObjs; num++) {
            buf.append(String.format("%010d 00000 n \n", offsets[num]));
        }
        buf.append("trailer\n<< /Size ").append(totalObjs + 1).append(" /Root 1 0 R >>\n");
        buf.append("startxref\n").append(xrefOffset).append("\n%%EOF");

        return buf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Escape tanda kurung/backslash sesuai spesifikasi PDF string literal; karakter di luar Latin-1 diganti '?'. */
    private static String escape(String raw) {
        StringBuilder sb = new StringBuilder();
        for (char c : raw.toCharArray()) {
            if (c > 255) {
                sb.append('?');
                continue;
            }
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
