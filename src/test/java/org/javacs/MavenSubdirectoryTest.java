package org.javacs;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.javacs.lsp.*;
import org.junit.Before;
import org.junit.Test;

/**
 * A maven project that is opened from one of its source directories, instead of from the directory
 * that contains pom.xml.
 */
public class MavenSubdirectoryTest {
    private static final Path WORKSPACE_ROOT =
            Paths.get("src/test/examples/maven-project/src").normalize();
    private static final Path FILE = FindResource.path("/org/javacs/example/GotoGuava.java");

    private static final List<Diagnostic> diagnostics = new ArrayList<>();
    private static final JavaLanguageServer server =
            LanguageServerFixture.getJavaLanguageServer(WORKSPACE_ROOT, diagnostics::add);

    @Before
    public void clearDiagnostics() {
        diagnostics.clear();
    }

    @Test
    public void lintsAgainstMavenDependencies() {
        server.lint(List.of(FILE));

        var errors = new ArrayList<Diagnostic>();
        for (var diagnostic : diagnostics) {
            if (diagnostic.severity == DiagnosticSeverity.Error) {
                errors.add(diagnostic);
            }
        }
        assertThat(errors, empty());
    }

    @Test
    public void gotoFindsMavenDependencySources() {
        var document = new TextDocumentIdentifier();
        document.uri = FILE.toUri();

        var position = new Position();
        position.line = 6; // new Gson();
        position.character = 14;

        var params = new TextDocumentPositionParams();
        params.textDocument = document;
        params.position = position;

        var locations = server.gotoDefinition(params).orElse(List.of());
        var names = new ArrayList<String>();
        for (var location : locations) {
            names.add(fileName(location.uri) + ":" + (location.range.start.line + 1));
        }

        assertThat(names, hasItem(startsWith("Gson.java:")));
    }

    private String fileName(URI uri) {
        switch (uri.getScheme()) {
            case "file":
                return Paths.get(uri).getFileName().toString();
            case "jar":
                var path = uri.getSchemeSpecificPart().substring("file://".length());
                return Paths.get(path).getFileName().toString();
            default:
                throw new RuntimeException("Don't know what to do with " + uri.getScheme());
        }
    }
}
