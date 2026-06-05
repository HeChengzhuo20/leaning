package edu.sustech.cs307;

import org.junit.jupiter.api.Test;

import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class DBEntryTest {
    @Test
    void splitMultipleStatementsOnOneLine() {
        assertThat(DBEntry.splitSqlStatements(
                "insert into t values (1, 'a', 18, 3.6); select * from t;"))
                .containsExactly(
                        "insert into t values (1, 'a', 18, 3.6)",
                        "select * from t");
    }

    @Test
    void keepSemicolonInsideStringLiteral() {
        assertThat(DBEntry.splitSqlStatements(
                "insert into t values (1, 'a;b', 18, 3.6); select * from t;"))
                .containsExactly(
                        "insert into t values (1, 'a;b', 18, 3.6)",
                        "select * from t");
    }

    @Test
    void keepSingleStatementWithoutSemicolonCompatible() {
        assertThat(DBEntry.splitSqlStatements("select * from t"))
                .containsExactly("select * from t");
    }

    @Test
    void recognizeStatementTerminatorOutsideStringLiteral() {
        String sql = "insert into t values (1, 'a', 18, 3.6);";

        assertThat(DBEntry.isStatementTerminator(sql, sql.length() - 1)).isTrue();
    }

    @Test
    void ignoreSemicolonInsideStringLiteral() {
        String sql = "insert into t values (1, 'a;b', 18, 3.6)";

        assertThat(DBEntry.isStatementTerminator(sql, sql.indexOf(';'))).isFalse();
    }

    @Test
    void ignoreSemicolonInsideStringLiteralWithEscapedQuote() {
        String sql = "insert into t values (1, 'a'';b', 18, 3.6);";

        assertThat(DBEntry.isStatementTerminator(sql, sql.indexOf(';'))).isFalse();
        assertThat(DBEntry.isStatementTerminator(sql, sql.length() - 1)).isTrue();
    }

    @Test
    void semicolonAcceptMovesDisplayToNextLine() throws Exception {
        ByteArrayInputStream input = new ByteArrayInputStream(
                "select * from t;".getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Terminal terminal = TerminalBuilder.builder()
                .system(false)
                .streams(input, output)
                .dumb(true)
                .build();
        LineReader reader = LineReaderBuilder.builder()
                .terminal(terminal)
                .build();
        invokePrivateLineReaderBinding("bindSemicolonAccept", reader);

        assertThat(reader.readLine("CS307-DB> ")).isEqualTo("select * from t;");
        assertThat(output.toString(StandardCharsets.UTF_8))
                .containsPattern("\\R;\\R");
    }

    private static void invokePrivateLineReaderBinding(String methodName, LineReader reader) throws Exception {
        Method method = DBEntry.class.getDeclaredMethod(methodName, LineReader.class);
        method.setAccessible(true);
        method.invoke(null, reader);
    }
}
