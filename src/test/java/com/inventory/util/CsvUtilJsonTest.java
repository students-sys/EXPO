package com.inventory.util;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class CsvUtilJsonTest {

    @Test
    void writesAndReadsJsonRecords() throws IOException {
        Path tempFile = Files.createTempFile("sibuk-json", ".json");
        try {
            CsvUtil.writeDataLines(tempFile, "username,password,role", List.of(
                    "staf,staf123,STAF",
                    "owner,owner123,OWNER"
            ));

            List<String> rows = CsvUtil.readDataLines(tempFile);
            assertEquals(2, rows.size());
            assertEquals("staf,staf123,STAF", rows.get(0));
            assertEquals("owner,owner123,OWNER", rows.get(1));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
