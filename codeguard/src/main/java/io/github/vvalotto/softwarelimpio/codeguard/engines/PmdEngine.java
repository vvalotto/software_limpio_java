package io.github.vvalotto.softwarelimpio.codeguard.engines;

import io.github.vvalotto.softwarelimpio.codeguard.CheckEngine;
import io.github.vvalotto.softwarelimpio.codeguard.CheckInfo;
import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardConfig;
import io.github.vvalotto.softwarelimpio.codeguard.EngineResult;
import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;

import net.sourceforge.pmd.PMDConfiguration;
import net.sourceforge.pmd.PmdAnalysis;
import net.sourceforge.pmd.lang.document.FileId;
import net.sourceforge.pmd.lang.rule.Rule;
import net.sourceforge.pmd.lang.rule.RuleSet;
import net.sourceforge.pmd.properties.PropertyDescriptor;
import net.sourceforge.pmd.reporting.Report;
import net.sourceforge.pmd.reporting.RuleViolation;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Verificaciones que se apoyan en PMD. Todas comparten una sola lectura del código. */
public final class PmdEngine implements CheckEngine {

    private static final String COMPLEXITY = "complexity";
    private static final int VERY_HIGH_COMPLEXITY = 20;
    private static final Pattern COMPLEXITY_VALUE = Pattern.compile("complexity of (\\d+)");

    @Override
    public String name() {
        return "PMD";
    }

    @Override
    public List<CheckInfo> checks() {
        return List.of(new CheckInfo(COMPLEXITY, 3));
    }

    @Override
    public EngineResult analyze(List<Path> files, Set<String> checks, CodeGuardConfig config) {
        PMDConfiguration pmd = new PMDConfiguration();
        pmd.setInputPathList(files);
        pmd.setIgnoreIncrementalAnalysis(true);
        try (PmdAnalysis analysis = PmdAnalysis.create(pmd)) {
            RuleSet design =
                    analysis.newRuleSetLoader().loadFromResource("category/java/design.xml");
            analysis.addRuleSet(
                    RuleSet.forSingleRule(
                            complexityRule(design, config.maxCyclomaticComplexity())));
            Report report = analysis.performAnalysisAndCollectReport();
            return new EngineResult(
                    report.getViolations().stream().map(PmdEngine::toFinding).toList(),
                    report.getProcessingErrors().stream()
                            .map(error ->
                                    new AnalysisFailure(
                                            "PMD",
                                            Optional.of(toPath(error.getFileId())),
                                            "No se pudo leer el archivo"))
                            .toList());
        }
    }

    private static Rule complexityRule(RuleSet design, int maxComplexity) {
        Rule rule = design.getRuleByName("CyclomaticComplexity").deepCopy();
        // PMD avisa cuando el valor alcanza el límite; el modelo, cuando lo supera.
        setInt(rule, "methodReportLevel", maxComplexity + 1);
        setInt(rule, "classReportLevel", Integer.MAX_VALUE);
        return rule;
    }

    @SuppressWarnings("unchecked")
    private static void setInt(Rule rule, String property, int value) {
        rule.setProperty((PropertyDescriptor<Integer>) rule.getPropertyDescriptor(property), value);
    }

    private static Finding toFinding(RuleViolation violation) {
        Matcher matcher = COMPLEXITY_VALUE.matcher(violation.getDescription());
        if (!matcher.find()) {
            throw new IllegalStateException(
                    "Mensaje de PMD inesperado: " + violation.getDescription());
        }
        int complexity = Integer.parseInt(matcher.group(1));
        String method = violation.getAdditionalInfo().get(RuleViolation.METHOD_NAME);
        return new Finding(
                COMPLEXITY,
                complexity > VERY_HIGH_COMPLEXITY ? Severity.ERROR : Severity.WARNING,
                "El método '"
                        + method
                        + "' tiene complejidad ciclomática "
                        + complexity
                        + ". Conviene dividirlo en métodos más chicos.",
                toPath(violation.getFileId()),
                violation.getBeginLine());
    }

    private static Path toPath(FileId file) {
        return Path.of(file.getOriginalPath());
    }
}
