package org.javacs;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * A bazel workspace can contain a pom.xml in one of its subdirectories. Opening a directory below
 * that pom.xml still belongs to the bazel workspace, the same as before pom.xml files in parent
 * directories were discovered.
 */
public class InferBazelPrecedenceTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void bazelWorkspaceTakesPrecedenceOverPomInParentDirectory() throws IOException {
        // WORKSPACE, tools/pom.xml, and tools/src is open
        folder.newFile("WORKSPACE");
        var toolsSrc = folder.newFolder("tools", "src");
        var pomXml = folder.getRoot().toPath().resolve("tools/pom.xml");
        Files.copy(Paths.get("src/test/examples/maven-project/pom.xml"), pomXml);

        var inferConfig = new InferConfig(toolsSrc.toPath());

        // The dependency of tools/pom.xml is only on the class path if maven is used
        var classPath = inferConfig.classPath();
        var docPath = inferConfig.buildDocPath();
        assertThat(classPath, not(hasItem(hasToString(endsWith("gson-2.8.9.jar")))));
        assertThat(docPath, not(hasItem(hasToString(endsWith("gson-2.8.9-sources.jar")))));
    }

    @After
    public void shutdownBazel() throws InterruptedException {
        // Don't leave a bazel server running for the temporary workspace
        try {
            new ProcessBuilder("bazel", "shutdown")
                    .directory(folder.getRoot())
                    .redirectError(ProcessBuilder.Redirect.INHERIT)
                    .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                    .start()
                    .waitFor();
        } catch (IOException e) {
            // No bazel to shut down
        }
    }
}
