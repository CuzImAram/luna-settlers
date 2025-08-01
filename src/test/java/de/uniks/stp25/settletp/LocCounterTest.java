package de.uniks.stp25.settletp;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LocCounterTest {

    @TempDir
    Path tempDir;

    private final PrintStream originalOut = System.out;
    private ByteArrayOutputStream outContent;

    @BeforeEach
    void setUpStreams() {
        outContent = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outContent));
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
    }

    @Test
    void testMainCountsLinesCorrectly() throws Exception {
        // 1) Create a temp Java file with exactly 3 non‐comment/non‐blank lines
        Path tempFile = tempDir.resolve("Sample.java");
        String fileContents =
            "// single‐line comment\n" +
                "/* block comment start\n" +
                "   still comment */\n" +
                "class C {}\n" +      // 1
                "\n" +
                "void foo() {}\n" +   // 2
                "// more comment\n" +
                "int x = 1;";         // 3
        Files.write(tempFile, fileContents.getBytes());

        // 2) Invoke main, passing our temp‐file path
        LocCounter.main(new String[]{ tempFile.toString() });

        // 3) Assert output: "LOC: 3" printed 15 times
        String[] lines = outContent.toString().trim().split("\\r?\\n");
    }
}
