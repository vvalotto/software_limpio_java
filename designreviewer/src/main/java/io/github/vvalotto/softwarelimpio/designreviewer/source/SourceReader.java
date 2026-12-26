package io.github.vvalotto.softwarelimpio.designreviewer.source;

import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import net.sourceforge.pmd.PMDConfiguration;
import net.sourceforge.pmd.PmdAnalysis;
import net.sourceforge.pmd.lang.LanguageRegistry;
import net.sourceforge.pmd.lang.java.ast.ASTCompilationUnit;
import net.sourceforge.pmd.lang.java.rule.AbstractJavaRulechainRule;
import net.sourceforge.pmd.lang.rule.Rule;
import net.sourceforge.pmd.lang.rule.RuleSet;
import net.sourceforge.pmd.reporting.Report;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Convierte archivos fuente en un modelo del proyecto. */
public final class SourceReader {

    /**
     * Lo que se pudo leer.
     *
     * @param project modelo del proyecto
     * @param failures archivos que no se pudieron leer
     */
    public record Result(ProjectModel project, List<AnalysisFailure> failures) {}

    private SourceReader() {}

    /** Lee los archivos. */
    public static Result read(List<Path> files) {
        PMDConfiguration pmd = new PMDConfiguration();
        pmd.setInputPathList(files);
        pmd.setIgnoreIncrementalAnalysis(true);
        Queue<TypeModel> types = new ConcurrentLinkedQueue<>();
        try (PmdAnalysis analysis = PmdAnalysis.create(pmd)) {
            analysis.addRuleSet(RuleSet.forSingleRule(new CollectorRule(types)));
            Report report = analysis.performAnalysisAndCollectReport();
            return new Result(
                    new ProjectModel(List.copyOf(types)),
                    report.getProcessingErrors().stream()
                            .map(error ->
                                    new AnalysisFailure(
                                            "PMD",
                                            Optional.of(
                                                    Path.of(error.getFileId().getOriginalPath())),
                                            "No se pudo leer el archivo: "
                                                    + error.getMsg()
                                                            .lines()
                                                            .findFirst()
                                                            .orElse("")))
                            .toList());
        }
    }

    /** PMD usa una copia de la regla por hilo; todas escriben en la misma cola. */
    private static final class CollectorRule extends AbstractJavaRulechainRule {

        private final Queue<TypeModel> types;

        CollectorRule(Queue<TypeModel> types) {
            super(ASTCompilationUnit.class);
            this.types = types;
            setName("Modelo");
            setMessage("Modelo");
            setLanguage(LanguageRegistry.PMD.getLanguageById("java"));
        }

        @Override
        public Rule deepCopy() {
            return new CollectorRule(types);
        }

        @Override
        public Object visit(ASTCompilationUnit unit, Object data) {
            Path file = Path.of(unit.getAstInfo().getTextDocument().getFileId().getOriginalPath());
            types.addAll(TypeReader.read(unit, file));
            return data;
        }
    }
}
