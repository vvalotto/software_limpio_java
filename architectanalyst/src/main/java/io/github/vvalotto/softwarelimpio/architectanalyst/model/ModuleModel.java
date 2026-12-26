package io.github.vvalotto.softwarelimpio.architectanalyst.model;

import java.nio.file.Path;
import java.time.Instant;

/**
 * Un módulo del proyecto.
 *
 * @param root carpeta del módulo
 * @param compiledAt momento en que se compiló su última clase
 */
public record ModuleModel(Path root, Instant compiledAt) {}
