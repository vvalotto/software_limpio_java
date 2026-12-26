package com.ejemplo.clinica.diseno;

/** Último eslabón de una jerarquía demasiado profunda. */
public class TomografoEspectral extends TomografoMulticorte {
}

class Equipo {
}

class EquipoMedico extends Equipo {
}

class EquipoDeImagen extends EquipoMedico {
}

class Tomografo extends EquipoDeImagen {
}

class TomografoHelicoidal extends Tomografo {
}

class TomografoMulticorte extends TomografoHelicoidal {
}
