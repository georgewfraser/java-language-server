package org.javacs;

import static org.junit.Assert.assertEquals;

import org.javacs.lsp.Diagnostic;
import org.javacs.lsp.DidCloseTextDocumentParams;
import org.javacs.lsp.DidOpenTextDocumentParams;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class DiagnosticRangeTest {
    @Test
    public void tabsCountAsOneCharacter() {
        var workspace = LanguageServerFixture.SIMPLE_WORKSPACE_ROOT;
        var diagnostics = new ArrayList<Diagnostic>();
        var server = LanguageServerFixture.getJavaLanguageServer(workspace, diagnostics::add);
        var file = workspace.resolve("Tabbed.java").toAbsolutePath();
        var open = new DidOpenTextDocumentParams();
        open.textDocument.uri = file.toUri();
        open.textDocument.text = "class Tabbed {\r\n\t\tMissing value;\r\n}";
        open.textDocument.languageId = "java";
        open.textDocument.version = 1;
        server.didOpenTextDocument(open);
        try {
            server.lint(List.of(file));
        } finally {
            var close = new DidCloseTextDocumentParams();
            close.textDocument.uri = file.toUri();
            server.didCloseTextDocument(close);
        }

        assertEquals(1, diagnostics.size());
        var range = diagnostics.get(0).range;
        assertEquals(1, range.start.line);
        assertEquals(2, range.start.character);
        assertEquals(1, range.end.line);
        assertEquals(9, range.end.character);
    }
}
