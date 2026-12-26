package io.github.vvalotto.softwarelimpio.designreviewer.bytecode;

import edu.umd.cs.findbugs.BugCollectionBugReporter;
import edu.umd.cs.findbugs.BugInstance;
import edu.umd.cs.findbugs.BugRankCategory;
import edu.umd.cs.findbugs.BugReporter;
import edu.umd.cs.findbugs.DetectorFactoryCollection;
import edu.umd.cs.findbugs.FindBugs2;
import edu.umd.cs.findbugs.Plugin;
import edu.umd.cs.findbugs.PluginException;
import edu.umd.cs.findbugs.Priorities;
import edu.umd.cs.findbugs.Project;
import edu.umd.cs.findbugs.SortedBugCollection;
import edu.umd.cs.findbugs.SourceLineAnnotation;
import edu.umd.cs.findbugs.config.UserPreferences;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Errores y vulnerabilidades que SpotBugs y Find Security Bugs encuentran en el código compilado.
 *
 * <p>Solo informa errores, problemas de concurrencia y de seguridad; de estilo y malas prácticas se
 * ocupa CodeGuard.
 */
public final class SpotBugsAnalyzer implements DesignAnalyzer {

    private static final Set<String> CATEGORIES =
            Set.of("CORRECTNESS", "MT_CORRECTNESS", "SECURITY");
    private static final String SECURITY_PLUGIN = "/plugins/findsecbugs-plugin.jar";

    @Override
    public String id() {
        return "spotbugs";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        if (project.types().isEmpty()) {
            return List.of();
        }
        Map<String, TypeModel> types =
                project.types().stream()
                        .collect(
                                Collectors.toMap(
                                        TypeModel::name, Function.identity(), (a, b) -> a));
        return run(CompiledClasses.foldersOf(project.types())).stream()
                .filter(bug -> CATEGORIES.contains(bug.getBugPattern().getCategory()))
                .filter(bug -> types.containsKey(bug.getPrimaryClass().getClassName()))
                .map(bug -> finding(bug, types.get(bug.getPrimaryClass().getClassName())))
                .toList();
    }

    private Finding finding(BugInstance bug, TypeModel type) {
        SourceLineAnnotation source = bug.getPrimarySourceLineAnnotation();
        return DesignFinding.of(id(), type)
                .at(source.getStartLine() > 0 ? source.getStartLine() : type.line())
                .criticalIf(bug.getBugRankCategory() == BugRankCategory.SCARIEST)
                .smell(bug.getType())
                .say("%s [%s]".formatted(bug.getMessageWithoutPrefix(), bug.getType()));
    }

    private static List<BugInstance> run(Set<Path> folders) {
        loadSecurityPlugin();
        try (Project classes = new Project();
                FindBugs2 engine = new FindBugs2()) {
            folders.forEach(folder -> classes.addFile(folder.toString()));
            BugCollectionBugReporter reporter = new BugCollectionBugReporter(classes);
            reporter.setErrorVerbosity(BugReporter.SILENT);
            reporter.setPriorityThreshold(Priorities.NORMAL_PRIORITY);
            engine.setProject(classes);
            engine.setBugReporter(reporter);
            engine.setDetectorFactoryCollection(DetectorFactoryCollection.instance());
            engine.setUserPreferences(UserPreferences.createDefaultUserPreferences());
            engine.execute();
            SortedBugCollection bugs = (SortedBugCollection) reporter.getBugCollection();
            if (!bugs.getErrors().isEmpty()) {
                throw new IllegalStateException(bugs.getErrors().iterator().next().getMessage());
            }
            return List.copyOf(bugs.getCollection());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("SpotBugs se interrumpió", e);
        }
    }

    /** SpotBugs guarda los plugins en un registro global: se carga una sola vez. */
    private static synchronized void loadSecurityPlugin() {
        if (Plugin.getByPluginId("com.h3xstream.findsecbugs") != null) {
            return;
        }
        try (InputStream content = SpotBugsAnalyzer.class.getResourceAsStream(SECURITY_PLUGIN)) {
            Path jar = Files.createTempFile("findsecbugs", ".jar");
            jar.toFile().deleteOnExit();
            Files.copy(content, jar, StandardCopyOption.REPLACE_EXISTING);
            Plugin.loadCustomPlugin(jar.toFile(), null);
        } catch (IOException | PluginException e) {
            throw new IllegalStateException("No se pudo cargar Find Security Bugs", e);
        }
    }
}
