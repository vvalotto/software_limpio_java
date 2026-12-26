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
import net.sourceforge.pmd.lang.rule.RuleSetLoader;
import net.sourceforge.pmd.properties.PropertyDescriptor;
import net.sourceforge.pmd.reporting.Report;
import net.sourceforge.pmd.reporting.RuleViolation;
import net.sourceforge.pmd.util.log.PmdReporter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Verificaciones que se apoyan en PMD. Todas comparten una sola lectura del código. */
public final class PmdEngine implements CheckEngine {

    private static final String COMPLEXITY = "complexity";
    private static final String COGNITIVE_COMPLEXITY = "cognitive_complexity";
    private static final String CYCLOMATIC_RULE = "CyclomaticComplexity";
    private static final String COGNITIVE_RULE = "CognitiveComplexity";
    private static final int VERY_HIGH_COMPLEXITY = 20;
    private static final Pattern COMPLEXITY_VALUE = Pattern.compile("complexity of (\\d+)");
    private static final Pattern QUOTED = Pattern.compile("'([^']+)'");
    private static final Map<String, PmdRule> FIXED_RULES =
            PmdRule.FIXED.stream()
                    .collect(Collectors.toUnmodifiableMap(PmdRule::name, Function.identity()));

    @Override
    public String name() {
        return "PMD";
    }

    @Override
    public List<CheckInfo> checks() {
        return List.of(
                new CheckInfo(PmdRule.SECURITY, 1),
                new CheckInfo(COMPLEXITY, 3),
                new CheckInfo(COGNITIVE_COMPLEXITY, 3),
                new CheckInfo(PmdRule.IMPORTS, 3),
                new CheckInfo(PmdRule.DEAD_CODE, 3),
                new CheckInfo(PmdRule.GENERAL, 3));
    }

    @Override
    public EngineResult analyze(List<Path> files, Set<String> checks, CodeGuardConfig config) {
        PMDConfiguration pmd = new PMDConfiguration();
        pmd.setInputPathList(files);
        pmd.setIgnoreIncrementalAnalysis(true);
        // Los avisos de PMD sobre sus propias reglas no le sirven a quien usa CodeGuard.
        pmd.setReporter(PmdReporter.quiet());
        try (PmdAnalysis analysis = PmdAnalysis.create(pmd)) {
            for (Rule rule : rules(analysis.newRuleSetLoader(), checks, config)) {
                analysis.addRuleSet(RuleSet.forSingleRule(rule));
            }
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

    private static List<Rule> rules(
            RuleSetLoader loader, Set<String> checks, CodeGuardConfig config) {
        Map<String, RuleSet> categories = new HashMap<>();
        List<Rule> rules = new ArrayList<>();
        for (PmdRule rule : PmdRule.FIXED) {
            if (checks.contains(rule.check())) {
                rules.add(load(loader, categories, rule.category(), rule.name()));
            }
        }
        // PMD avisa cuando el valor alcanza el límite; el modelo, cuando lo supera.
        if (checks.contains(COMPLEXITY)) {
            Rule rule = load(loader, categories, "design", CYCLOMATIC_RULE);
            set(rule, "methodReportLevel", config.maxCyclomaticComplexity() + 1);
            set(rule, "classReportLevel", Integer.MAX_VALUE);
            rules.add(rule);
        }
        if (checks.contains(COGNITIVE_COMPLEXITY)) {
            Rule rule = load(loader, categories, "design", COGNITIVE_RULE);
            set(rule, "reportLevel", config.maxCognitiveComplexity() + 1);
            rules.add(rule);
        }
        return rules;
    }

    private static Rule load(
            RuleSetLoader loader, Map<String, RuleSet> categories, String category, String name) {
        Rule rule =
                categories
                        .computeIfAbsent(
                                category,
                                key -> loader.loadFromResource("category/java/" + key + ".xml"))
                        .getRuleByName(name)
                        .deepCopy();
        if ("EmptyCatchBlock".equals(name)) {
            set(rule, "allowCommentedBlocks", true);
        }
        return rule;
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(Rule rule, String property, T value) {
        rule.setProperty((PropertyDescriptor<T>) rule.getPropertyDescriptor(property), value);
    }

    private static Finding toFinding(RuleViolation violation) {
        String rule = violation.getRule().getName();
        return switch (rule) {
            case CYCLOMATIC_RULE -> {
                int value = complexity(violation);
                yield finding(
                        violation,
                        COMPLEXITY,
                        value > VERY_HIGH_COMPLEXITY ? Severity.ERROR : Severity.WARNING,
                        ("El método '%s' tiene complejidad ciclomática %d."
                                        + " Conviene dividirlo en métodos más chicos.")
                                .formatted(methodName(violation), value));
            }
            case COGNITIVE_RULE ->
                    finding(
                            violation,
                            COGNITIVE_COMPLEXITY,
                            Severity.WARNING,
                            ("El método '%s' tiene complejidad cognitiva %d."
                                            + " Conviene reducir el anidamiento.")
                                    .formatted(methodName(violation), complexity(violation)));
            default -> {
                PmdRule known = FIXED_RULES.get(rule);
                yield finding(
                        violation,
                        known.check(),
                        known.severity(),
                        known.message().formatted(subject(violation)));
            }
        };
    }

    private static Finding finding(
            RuleViolation violation, String check, Severity severity, String message) {
        return new Finding(
                check, severity, message, toPath(violation.getFileId()), violation.getBeginLine());
    }

    private static int complexity(RuleViolation violation) {
        Matcher matcher = COMPLEXITY_VALUE.matcher(violation.getDescription());
        if (!matcher.find()) {
            throw new IllegalStateException(
                    "Mensaje de PMD inesperado: " + violation.getDescription());
        }
        return Integer.parseInt(matcher.group(1));
    }

    private static String methodName(RuleViolation violation) {
        return violation.getAdditionalInfo().get(RuleViolation.METHOD_NAME);
    }

    /** Elemento que PMD nombra entre comillas en su mensaje. */
    private static String subject(RuleViolation violation) {
        Matcher matcher = QUOTED.matcher(violation.getDescription());
        return matcher.find() ? matcher.group(1) : "";
    }

    private static Path toPath(FileId file) {
        return Path.of(file.getOriginalPath());
    }
}
