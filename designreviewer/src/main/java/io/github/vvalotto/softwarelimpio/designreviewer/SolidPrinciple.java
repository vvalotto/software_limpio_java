package io.github.vvalotto.softwarelimpio.designreviewer;

/** Principios SOLID, para clasificar hallazgos. */
public enum SolidPrinciple {
    S("Responsabilidad única"),
    O("Abierto a extensión, cerrado a modificación"),
    L("Sustitución de Liskov"),
    I("Segregación de interfaces"),
    D("Inversión de dependencias");

    private final String title;

    SolidPrinciple(String title) {
        this.title = title;
    }

    /** Nombre completo. */
    public String title() {
        return title;
    }
}
