package io.github.vvalotto.softwarelimpio.core.cli;

import picocli.CommandLine.IVersionProvider;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Spec;

import java.util.Optional;

/** Versión del ejecutable, que se escribe en el JAR al compilarlo. */
public final class Version implements IVersionProvider {

    @Spec private CommandSpec spec;

    @Override
    public String[] getVersion() {
        String version =
                Optional.ofNullable(Version.class.getPackage().getImplementationVersion())
                        .orElse("sin empaquetar");
        return new String[] {spec.name() + " para Java " + version};
    }
}
